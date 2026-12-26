package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AdaptiveAudioEngine
import com.example.audio.SfxType
import com.example.data.TerraRepository
import com.example.model.AiCreation
import com.example.model.DailyMission
import com.example.model.GameCatalog
import com.example.model.LabWaveEntry
import com.example.model.LabWavePreset
import com.example.model.MissionProgressDelta
import com.example.model.UpgradeState
import com.example.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface DataUiState<out T> {
    data object Loading : DataUiState<Nothing>
    data class Success<T>(val data: T) : DataUiState<T>
    data class Error(val message: String) : DataUiState<Nothing>
}

class ProgressionViewModel(
    private val repository: TerraRepository,
    val audio: AdaptiveAudioEngine,
    private val displayName: String,
    private val photoUrl: String?,
) : ViewModel() {

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    val profileState: StateFlow<DataUiState<UserProfile?>> = repository.observeProfile()
        .map<UserProfile?, DataUiState<UserProfile?>> { profile ->
            if (profile != null) {
                audio.updateSettings(
                    musicOn = profile.musicEnabled,
                    sfxOn = profile.sfxEnabled,
                    musicVol = profile.musicVolume.toFloat(),
                    sfxVol = profile.sfxVolume.toFloat(),
                )
            }
            DataUiState.Success(profile)
        }
        .catch { error ->
            val fe = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fe == null && error is CancellationException) throw error
            emit(DataUiState.Error((fe ?: error).message ?: "Không thể tải hồ sơ người chơi."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), DataUiState.Loading)

    val upgradesState: StateFlow<List<UpgradeState>> = repository.observeUpgrades()
        .catch { error ->
            val fe = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fe == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val missionsState: StateFlow<List<DailyMission>> = repository.observeMissions()
        .catch { error ->
            val fe = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fe == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val labWavesState: StateFlow<List<LabWavePreset>> = repository.observeLabWaves()
        .catch { error ->
            val fe = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fe == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val aiCreationsState: StateFlow<List<AiCreation>> = repository.observeAiCreations()
        .catch { error ->
            val fe = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fe == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    init {
        viewModelScope.launch {
            repository.ensureInitialized(displayName, photoUrl)
            audio.startMusic("meadow")
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun levelFor(category: String, entityId: String): Int =
        upgradesState.value.firstOrNull { it.category == category && it.entityId == entityId }?.level?.toInt()?.coerceIn(1, 5) ?: 1

    fun visualTierFor(category: String, entityId: String): Int =
        upgradesState.value.firstOrNull { it.category == category && it.entityId == entityId }?.selectedVisualTier?.toInt()?.coerceIn(1, 5) ?: levelFor(category, entityId)

    fun customSkinFileFor(category: String, entityId: String): String? =
        upgradesState.value.firstOrNull { it.category == category && it.entityId == entityId }?.customSkinFile

    fun plantLevelsMap(): Map<String, Int> = GameCatalog.plants.associate { it.id to levelFor("plant", it.id) }
    fun plantVisualMap(): Map<String, Int> = GameCatalog.plants.associate { it.id to visualTierFor("plant", it.id) }
    fun zombieLevelsMap(): Map<String, Int> = GameCatalog.zombies.associate { it.id to levelFor("zombie", it.id) }
    fun yardLevelsMap(): Map<String, Int> = GameCatalog.yardUpgrades.associate { it.id to levelFor("yard", it.id) }

    fun upgradeEntity(category: String, entityId: String, nextLevel: Int, coinCost: Int, gemCost: Int) {
        viewModelScope.launch {
            val res = repository.purchaseUpgrade(category, entityId, nextLevel, coinCost, gemCost)
            res.onSuccess {
                audio.playSfx(SfxType.UPGRADE_OK)
                _toastMessage.value = "Nâng cấp thành công lên Cấp $nextLevel!"
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Không thể nâng cấp."
            }
        }
    }

    fun chooseVisualTier(category: String, entityId: String, tier: Int, curLevel: Int) {
        viewModelScope.launch {
            repository.selectVisualTier(category, entityId, tier, curLevel)
            audio.playSfx(SfxType.UI_TAP)
        }
    }

    fun claimMissionReward(mission: DailyMission) {
        viewModelScope.launch {
            val res = repository.claimMission(mission)
            res.onSuccess {
                audio.playSfx(SfxType.MISSION_CLAIM)
                _toastMessage.value = "Đã nhận +${mission.rewardCoins} Vàng & +${mission.rewardGems} Đá Quý!"
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Chưa thể nhận thưởng."
            }
        }
    }

    fun claimDailyLogin(coins: Int, gems: Int) {
        viewModelScope.launch {
            val res = repository.claimDailyLogin(coins, gems)
            res.onSuccess {
                audio.playSfx(SfxType.VICTORY)
                _toastMessage.value = "Điểm danh thành công: +$coins Vàng, +$gems Đá Quý!"
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Đã điểm danh hôm nay."
            }
        }
    }

    fun recordBattleResult(
        coins: Int,
        gems: Int,
        stageCleared: Int?,
        endlessWave: Int?,
        delta: MissionProgressDelta,
    ) {
        viewModelScope.launch {
            repository.grantBattleRewards(coins, gems, stageCleared, endlessWave, delta)
        }
    }

    fun toggleMusic() {
        val profile = (profileState.value as? DataUiState.Success)?.data ?: return
        val next = !profile.musicEnabled
        audio.updateSettings(next, profile.sfxEnabled, profile.musicVolume.toFloat(), profile.sfxVolume.toFloat())
        viewModelScope.launch {
            repository.updateAudioSettings(next, profile.sfxEnabled, profile.musicVolume, profile.sfxVolume)
        }
    }

    fun toggleSfx() {
        val profile = (profileState.value as? DataUiState.Success)?.data ?: return
        val next = !profile.sfxEnabled
        audio.updateSettings(profile.musicEnabled, next, profile.musicVolume.toFloat(), profile.sfxVolume.toFloat())
        viewModelScope.launch {
            repository.updateAudioSettings(profile.musicEnabled, next, profile.musicVolume, profile.sfxVolume)
        }
    }

    fun saveLabPreset(name: String, mapId: String, sun: Int, entries: List<LabWaveEntry>) {
        viewModelScope.launch {
            val res = repository.saveLabPreset(name, mapId, sun, entries)
            res.onSuccess {
                audio.playSfx(SfxType.UPGRADE_OK)
                _toastMessage.value = "Đã lưu kịch bản '$name' lên đám mây!"
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Lưu thất bại."
            }
        }
    }

    fun deleteLabPreset(id: String) {
        viewModelScope.launch {
            repository.deleteLabPreset(id)
            _toastMessage.value = "Đã xóa kịch bản thử nghiệm."
        }
    }

    fun todayKey(): String = repository.todayKey()

    override fun onCleared() {
        super.onCleared()
        audio.stopMusic()
    }
}
