package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Chiến Binh Terra",
    val coins: Long = 600L,
    val gems: Long = 45L,
    val highestStage: Long = 1L,
    val endlessBestWave: Long = 0L,
    val loginStreak: Long = 0L,
    val lastClaimDate: String = "",
    val musicEnabled: Boolean = true,
    val sfxEnabled: Boolean = true,
    val musicVolume: Double = 0.72,
    val sfxVolume: Double = 0.85,
    val photoUrl: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UpgradeState(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = "plant",
    val entityId: String = "",
    val level: Long = 1L,
    val selectedVisualTier: Long = 1L,
    val customSkinFile: String? = null,
    val customSkinPrompt: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DailyMission(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dayKey: String = "",
    val missionType: String = "",
    val title: String = "",
    val progress: Long = 0L,
    val target: Long = 1L,
    val rewardCoins: Long = 0L,
    val rewardGems: Long = 0L,
    val claimed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LabWaveEntry(
    val zombieType: String = "walker_imp",
    val lane: Long = 0L,
    val count: Long = 3L,
    val delaySec: Long = 2L,
    val speedMult: Double = 1.0,
) {
    fun toMap(): Map<String, Any> = mapOf(
        "zombieType" to zombieType,
        "lane" to lane.coerceIn(0L, 4L),
        "count" to count.coerceIn(1L, 12L),
        "delaySec" to delaySec.coerceIn(0L, 60L),
        "speedMult" to speedMult.coerceIn(0.5, 2.5),
    )

    companion object {
        fun fromMap(map: Map<*, *>): LabWaveEntry = LabWaveEntry(
            zombieType = map["zombieType"] as? String ?: "walker_imp",
            lane = (map["lane"] as? Number)?.toLong() ?: 0L,
            count = (map["count"] as? Number)?.toLong() ?: 2L,
            delaySec = (map["delaySec"] as? Number)?.toLong() ?: 2L,
            speedMult = (map["speedMult"] as? Number)?.toDouble() ?: 1.0,
        )
    }
}

@Keep
@IgnoreExtraProperties
data class LabWavePreset(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val mapId: String = "meadow",
    val startingSun: Long = 350L,
    val entries: List<Map<String, Any>> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun parsedEntries(): List<LabWaveEntry> = entries.map { LabWaveEntry.fromMap(it) }
}

@Keep
@IgnoreExtraProperties
data class AiCreation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val creationType: String = "skin",
    val title: String = "",
    val prompt: String = "",
    val imageSize: String? = null,
    val targetEntityId: String? = null,
    val responseText: String? = null,
    val localImagePath: String? = null,
    val mapId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class MissionProgressDelta(
    val defeatedTotal: Int = 0,
    val defeatedFlying: Int = 0,
    val laserKills: Int = 0,
    val plantsPlanted: Int = 0,
    val sunCollected: Int = 0,
    val labCompleted: Int = 0,
    val upgradesDone: Int = 0,
    val stagesWon: Int = 0,
)
