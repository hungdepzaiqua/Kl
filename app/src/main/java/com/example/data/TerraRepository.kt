package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.AiCreation
import com.example.model.DailyMission
import com.example.model.LabWaveEntry
import com.example.model.LabWavePreset
import com.example.model.MissionProgressDelta
import com.example.model.UpgradeState
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class TerraRepository(private val db: FirebaseFirestore) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Người chơi cần đăng nhập Google trước khi truy cập dữ liệu.")

    fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun observeProfile(): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fe ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeUpgrades(): Flow<List<UpgradeState>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/upgrades"
        emitAll(
            userDoc(uid).collection("upgrades").snapshots()
                .map { snap -> snap.toObjects(UpgradeState::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMissions(): Flow<List<DailyMission>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/missions"
        emitAll(
            userDoc(uid).collection("missions").snapshots()
                .map { snap -> snap.toObjects(DailyMission::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeLabWaves(): Flow<List<LabWavePreset>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/labWaves"
        emitAll(
            userDoc(uid).collection("labWaves").snapshots()
                .map { snap -> snap.toObjects(LabWavePreset::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAiCreations(): Flow<List<AiCreation>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/aiCreations"
        emitAll(
            userDoc(uid).collection("aiCreations").snapshots()
                .map { snap -> snap.toObjects(AiCreation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureInitialized(displayName: String, photoUrl: String?): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            path = ref.path
            val snap = ref.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to displayName.take(60).ifBlank { "Chiến Binh Terra" },
                    "coins" to 650L,
                    "gems" to 50L,
                    "highestStage" to 1L,
                    "endlessBestWave" to 0L,
                    "loginStreak" to 0L,
                    "lastClaimDate" to "",
                    "musicEnabled" to true,
                    "sfxEnabled" to true,
                    "musicVolume" to 0.72,
                    "sfxVolume" to 0.85,
                    "photoUrl" to photoUrl?.take(500),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                ref.set(payload).await()
            }
            ensureDailyMissions(uid, todayKey())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun ensureDailyMissions(uid: String, day: String) {
        val col = userDoc(uid).collection("missions")
        val existing = col.get().await()
        val hasToday = existing.documents.any { it.getString("dayKey") == day }
        if (hasToday) return

        val defaults = listOf(
            Triple("m_defeat_flying", "defeat_flying", "Hạ 8 Zombie Biết Bay" to Triple(8L, 220L, 10L)),
            Triple("m_laser_kills", "laser_kills", "Hạ 10 Quái Bằng Tia Laser" to Triple(10L, 260L, 12L)),
            Triple("m_plant_total", "plants_planted", "Trồng 15 Cây Bảo Vệ Sân" to Triple(15L, 180L, 8L)),
            Triple("m_sun_collect", "sun_collected", "Thu Thập 800 Năng Lượng Nắng" to Triple(800L, 200L, 10L)),
            Triple("m_upgrade", "upgrades_done", "Nâng Cấp 1 Cây / Zombie / Sân" to Triple(1L, 250L, 15L)),
            Triple("m_lab_trial", "lab_completed", "Chơi 1 Đợt Ở Phòng Thí Nghiệm" to Triple(1L, 300L, 18L)),
        )
        defaults.forEach { (id, type, pair) ->
            val (title, reward) = pair
            val payload = mapOf(
                "userId" to uid,
                "dayKey" to day,
                "missionType" to type,
                "title" to title,
                "progress" to 0L,
                "target" to reward.first,
                "rewardCoins" to reward.second,
                "rewardGems" to reward.third,
                "claimed" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            col.document(id).set(payload).await()
        }
    }

    suspend fun updateAudioSettings(
        musicEnabled: Boolean,
        sfxEnabled: Boolean,
        musicVolume: Double,
        sfxVolume: Double,
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            path = ref.path
            ref.update(
                mapOf(
                    "musicEnabled" to musicEnabled,
                    "sfxEnabled" to sfxEnabled,
                    "musicVolume" to musicVolume.coerceIn(0.0, 1.0),
                    "sfxVolume" to sfxVolume.coerceIn(0.0, 1.0),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun purchaseUpgrade(
        category: String,
        entityId: String,
        nextLevel: Int,
        coinCost: Int,
        gemCost: Int,
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val uRef = userDoc(uid)
            val upId = "${category}_${entityId}"
            val upRef = uRef.collection("upgrades").document(upId)
            path = upRef.path

            val profileSnap = uRef.get().await()
            val curCoins = profileSnap.getLong("coins") ?: 0L
            val curGems = profileSnap.getLong("gems") ?: 0L
            if (curCoins < coinCost || curGems < gemCost) {
                return Result.failure(IllegalStateException("Không đủ Vàng hoặc Đá Quý để nâng cấp."))
            }

            val existingUp = upRef.get().await()
            val batch = db.batch()
            batch.update(
                uRef,
                mapOf(
                    "coins" to (curCoins - coinCost).coerceAtLeast(0L),
                    "gems" to (curGems - gemCost).coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            if (existingUp.exists()) {
                batch.update(
                    upRef,
                    mapOf(
                        "level" to nextLevel.coerceIn(1, 5).toLong(),
                        "selectedVisualTier" to nextLevel.coerceIn(1, 5).toLong(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            } else {
                batch.set(
                    upRef,
                    mapOf(
                        "userId" to uid,
                        "category" to category,
                        "entityId" to entityId,
                        "level" to nextLevel.coerceIn(1, 5).toLong(),
                        "selectedVisualTier" to nextLevel.coerceIn(1, 5).toLong(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.commit().await()
            applyMissionDelta(MissionProgressDelta(upgradesDone = 1))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun selectVisualTier(category: String, entityId: String, tier: Int, currentLevel: Int): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val upRef = userDoc(uid).collection("upgrades").document("${category}_${entityId}")
            path = upRef.path
            val snap = upRef.get().await()
            val clampedTier = tier.coerceIn(1, currentLevel.coerceIn(1, 5))
            if (snap.exists()) {
                upRef.update(
                    mapOf(
                        "selectedVisualTier" to clampedTier.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                upRef.set(
                    mapOf(
                        "userId" to uid,
                        "category" to category,
                        "entityId" to entityId,
                        "level" to currentLevel.coerceIn(1, 5).toLong(),
                        "selectedVisualTier" to clampedTier.toLong(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun equipCustomSkin(
        category: String,
        entityId: String,
        localFileName: String,
        prompt: String,
        currentLevel: Int,
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val upRef = userDoc(uid).collection("upgrades").document("${category}_${entityId}")
            path = upRef.path
            val snap = upRef.get().await()
            if (snap.exists()) {
                upRef.update(
                    mapOf(
                        "customSkinFile" to localFileName.take(200),
                        "customSkinPrompt" to prompt.take(400),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                upRef.set(
                    mapOf(
                        "userId" to uid,
                        "category" to category,
                        "entityId" to entityId,
                        "level" to currentLevel.coerceIn(1, 5).toLong(),
                        "selectedVisualTier" to currentLevel.coerceIn(1, 5).toLong(),
                        "customSkinFile" to localFileName.take(200),
                        "customSkinPrompt" to prompt.take(400),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun grantBattleRewards(
        coinsWon: Int,
        gemsWon: Int,
        stageCleared: Int?,
        endlessWave: Int?,
        delta: MissionProgressDelta,
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val uRef = userDoc(uid)
            path = uRef.path
            val snap = uRef.get().await()
            val curCoins = snap.getLong("coins") ?: 0L
            val curGems = snap.getLong("gems") ?: 0L
            val curStage = snap.getLong("highestStage") ?: 1L
            val curBest = snap.getLong("endlessBestWave") ?: 0L
            val nextStage = if (stageCleared != null) maxOf(curStage, (stageCleared + 1).coerceAtMost(12).toLong()) else curStage
            val nextBest = if (endlessWave != null) maxOf(curBest, endlessWave.toLong()) else curBest
            uRef.update(
                mapOf(
                    "coins" to (curCoins + coinsWon).coerceAtLeast(0L),
                    "gems" to (curGems + gemsWon).coerceAtLeast(0L),
                    "highestStage" to nextStage,
                    "endlessBestWave" to nextBest,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            applyMissionDelta(delta)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun applyMissionDelta(delta: MissionProgressDelta): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val col = userDoc(uid).collection("missions")
            path = col.path
            val snaps = col.get().await()
            val batch = db.batch()
            var any = false
            snaps.documents.forEach { doc ->
                val type = doc.getString("missionType") ?: return@forEach
                val claimed = doc.getBoolean("claimed") ?: false
                if (claimed) return@forEach
                val add = when (type) {
                    "defeat_flying" -> delta.defeatedFlying
                    "laser_kills" -> delta.laserKills
                    "plants_planted" -> delta.plantsPlanted
                    "sun_collected" -> delta.sunCollected
                    "upgrades_done" -> delta.upgradesDone
                    "lab_completed" -> delta.labCompleted
                    else -> 0
                }
                if (add > 0) {
                    val cur = doc.getLong("progress") ?: 0L
                    val target = doc.getLong("target") ?: 1L
                    val next = (cur + add).coerceAtMost(target)
                    if (next != cur) {
                        batch.update(
                            doc.reference,
                            mapOf(
                                "progress" to next,
                                "updatedAt" to FieldValue.serverTimestamp(),
                            )
                        )
                        any = true
                    }
                }
            }
            if (any) batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun claimMission(mission: DailyMission): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val uRef = userDoc(uid)
            val mRef = uRef.collection("missions").document(mission.id)
            path = mRef.path
            if (mission.claimed || mission.progress < mission.target) {
                return Result.failure(IllegalStateException("Nhiệm vụ chưa đủ điều kiện nhận thưởng."))
            }
            val uSnap = uRef.get().await()
            val curCoins = uSnap.getLong("coins") ?: 0L
            val curGems = uSnap.getLong("gems") ?: 0L
            val batch = db.batch()
            batch.update(
                mRef,
                mapOf("claimed" to true, "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.update(
                uRef,
                mapOf(
                    "coins" to curCoins + mission.rewardCoins,
                    "gems" to curGems + mission.rewardGems,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun claimDailyLogin(coins: Int, gems: Int): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val uRef = userDoc(uid)
            path = uRef.path
            val today = todayKey()
            val snap = uRef.get().await()
            if (snap.getString("lastClaimDate") == today) {
                return Result.failure(IllegalStateException("Hôm nay bạn đã điểm danh rồi!"))
            }
            val curStreak = (snap.getLong("loginStreak") ?: 0L).toInt()
            val nextStreak = if (curStreak >= 7) 1L else (curStreak + 1).toLong()
            val curCoins = snap.getLong("coins") ?: 0L
            val curGems = snap.getLong("gems") ?: 0L
            uRef.update(
                mapOf(
                    "loginStreak" to nextStreak,
                    "lastClaimDate" to today,
                    "coins" to curCoins + coins,
                    "gems" to curGems + gems,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveLabPreset(
        name: String,
        mapId: String,
        startingSun: Int,
        entries: List<LabWaveEntry>,
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("labWaves").document()
            path = ref.path
            require(entries.isNotEmpty()) { "Cần ít nhất 1 nhóm zombie." }
            val payload = mapOf(
                "userId" to uid,
                "name" to name.trim().take(80).ifBlank { "Đợt Thử Nghiệm" },
                "mapId" to mapId,
                "startingSun" to startingSun.coerceIn(50, 5000).toLong(),
                "entries" to entries.take(20).map { it.toMap() },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteLabPreset(id: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("labWaves").document(id)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAiCreation(
        creationType: String,
        title: String,
        prompt: String,
        imageSize: String? = null,
        targetEntityId: String? = null,
        responseText: String? = null,
        localImagePath: String? = null,
        mapId: String? = null,
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("aiCreations").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "creationType" to creationType,
                "title" to title.trim().take(120).ifBlank { "Sáng tạo AI" },
                "prompt" to prompt.trim().take(1000).ifBlank { "Yêu cầu AI" },
                "imageSize" to imageSize,
                "targetEntityId" to targetEntityId?.take(60),
                "responseText" to responseText?.take(20000),
                "localImagePath" to localImagePath?.take(300),
                "mapId" to mapId?.take(40),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }
}
