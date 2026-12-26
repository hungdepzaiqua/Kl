package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.audio.SfxType
import com.example.model.GameCatalog
import com.example.model.LabWaveEntry
import com.example.model.MissionProgressDelta
import com.example.model.StageDef
import com.example.model.TargetLayer
import kotlin.math.abs
import kotlin.math.max
import kotlin.random.Random

const val GRID_ROWS = 5
const val GRID_COLS = 9

enum class BattlePhase {
    INTRO_SWEEP,
    COUNTDOWN_READY,
    COUNTDOWN_SET,
    COUNTDOWN_CLASH,
    PLAYING,
    PAUSED,
    VICTORY,
    DEFEAT,
}

enum class BattleMode { CAMPAIGN, ENDLESS, LAB }

data class BattleConfig(
    val mode: BattleMode,
    val mapId: String,
    val stage: StageDef? = null,
    val labEntries: List<LabWaveEntry> = emptyList(),
    val labStartingSun: Int = 400,
    val plantLevels: Map<String, Int> = emptyMap(),
    val plantVisualTiers: Map<String, Int> = emptyMap(),
    val zombieLevels: Map<String, Int> = emptyMap(),
    val yardLevels: Map<String, Int> = emptyMap(),
)

data class PlantEntity(
    val uid: Int,
    val plantId: String,
    val row: Int,
    val col: Int,
    val hp: Float,
    val maxHp: Float,
    val level: Int,
    val visualTier: Int,
    val cooldown: Float = 0.5f,
    val animPhase: Float = 0f,
    val attackRecoil: Float = 0f,
    val chargeGlow: Float = 0f,
    val hitFlash: Float = 0f,
)

data class ZombieEntity(
    val uid: Int,
    val zombieId: String,
    val row: Int,
    val x: Float, // 0f..9.5f in tile units
    val hp: Float,
    val maxHp: Float,
    val speed: Float,
    val dps: Float,
    val isFlying: Boolean,
    val isBoss: Boolean,
    val level: Int,
    val slowTimer: Float = 0f,
    val freezeTimer: Float = 0f,
    val animPhase: Float = 0f,
    val hitFlash: Float = 0f,
    val attacking: Boolean = false,
)

data class ProjectileEntity(
    val uid: Int,
    val kind: String, // "volt", "flak", "frost", "plasma"
    val row: Int,
    val x: Float,
    val yOffset: Float, // -0.55f airborne, 0f ground
    val vx: Float,
    val damage: Float,
    val targetLayer: TargetLayer,
    val splashRadius: Float = 0f,
    val isSlow: Boolean = false,
    val color: Color,
)

data class LaserBeamEffect(
    val uid: Int,
    val row: Int,
    val startCol: Float,
    val endX: Float,
    val life: Float,
    val maxLife: Float,
    val color: Color,
    val isChrono: Boolean = false,
    val isTurret: Boolean = false,
)

data class SunOrb(
    val uid: Int,
    val x: Float, // tile units 0..9
    val y: Float, // row units 0..5
    val targetY: Float,
    val value: Int,
    val age: Float = 0f,
    val beingMagneted: Boolean = false,
)

data class ParticleFx(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val life: Float,
    val maxLife: Float,
    val radius: Float,
    val color: Color,
)

data class FloatingText(
    val x: Float,
    val y: Float,
    val text: String,
    val color: Color,
    val life: Float,
    val maxLife: Float,
)

data class YardTurret(
    val row: Int,
    val ready: Boolean = true,
    val firingTimer: Float = 0f,
)

data class PendingSpawn(
    val spawnTime: Float,
    val zombieId: String,
    val row: Int,
    val speedMult: Float = 1f,
)

data class BattleUiState(
    val phase: BattlePhase = BattlePhase.INTRO_SWEEP,
    val mode: BattleMode = BattleMode.CAMPAIGN,
    val mapId: String = "meadow",
    val stageTitle: String = "",
    val sun: Int = 250,
    val score: Int = 0,
    val currentWave: Int = 1,
    val totalWaves: Int = 4,
    val introProgress: Float = 0f, // 0..1 camera sweep
    val gameTime: Float = 0f,
    val speedMult: Float = 1f,
    val selectedPlantId: String? = "sun_dynamo",
    val shovelActive: Boolean = false,
    val ultimateCharge: Float = 0f, // 0..100
    val deckCooldowns: Map<String, Float> = emptyMap(),
    val plants: List<PlantEntity> = emptyList(),
    val zombies: List<ZombieEntity> = emptyList(),
    val projectiles: List<ProjectileEntity> = emptyList(),
    val lasers: List<LaserBeamEffect> = emptyList(),
    val sunOrbs: List<SunOrb> = emptyList(),
    val particles: List<ParticleFx> = emptyList(),
    val floatingTexts: List<FloatingText> = emptyList(),
    val turrets: List<YardTurret> = emptyList(),
    val yardFenceLevel: Int = 1,
    val yardFrostLevel: Int = 1,
    val yardSolarLevel: Int = 1,
    val yardMagnetLevel: Int = 1,
    val yardTurretLevel: Int = 1,
    val hugeWaveBannerTimer: Float = 0f,
    val shakeIntensity: Float = 0f,
    val defeatedTotal: Int = 0,
    val defeatedFlying: Int = 0,
    val laserKills: Int = 0,
    val plantsPlanted: Int = 0,
    val sunCollected: Int = 0,
    val rewardCoins: Int = 0,
    val rewardGems: Int = 0,
)

class GameSimulation(
    val config: BattleConfig,
    private val onSfx: (SfxType) -> Unit,
    private val onHugeWaveChanged: (Boolean) -> Unit,
) {
    private var nextUid = 1
    private val mapDef = GameCatalog.mapById(config.mapId)
    private val yardTurretLvl = (config.yardLevels["yard_turret"] ?: 1).coerceIn(1, 5)
    private val yardSolarLvl = (config.yardLevels["yard_solar"] ?: 1).coerceIn(1, 5)
    private val yardFenceLvl = (config.yardLevels["yard_fence"] ?: 1).coerceIn(1, 5)
    private val yardFrostLvl = (config.yardLevels["yard_frost_grid"] ?: 1).coerceIn(1, 5)
    private val yardMagnetLvl = (config.yardLevels["yard_magnet"] ?: 1).coerceIn(1, 5)

    private var spawnQueue = mutableListOf<PendingSpawn>()
    private var nextSkySunTimer = 3.0f
    private var endlessWaveTimer = 0f
    private var phaseTimer = 0f
    private var lastHugeWaveFlag = false
    private var prePausePhase = BattlePhase.PLAYING

    var state = BattleUiState(
        phase = BattlePhase.INTRO_SWEEP,
        mode = config.mode,
        mapId = config.mapId,
        stageTitle = when (config.mode) {
            BattleMode.CAMPAIGN -> config.stage?.title ?: mapDef.name
            BattleMode.ENDLESS -> "Vô Tận • ${mapDef.name}"
            BattleMode.LAB -> "Phòng Thí Nghiệm • ${mapDef.name}"
        },
        sun = when (config.mode) {
            BattleMode.LAB -> config.labStartingSun
            else -> (config.stage?.startingSun ?: 275) + mapDef.startingSunBonus + (yardSolarLvl - 1) * 40
        },
        totalWaves = when (config.mode) {
            BattleMode.CAMPAIGN -> config.stage?.totalWaves ?: 4
            BattleMode.ENDLESS -> 999
            BattleMode.LAB -> max(1, (config.labEntries.maxOfOrNull { it.delaySec } ?: 10L).toInt() / 10 + 1)
        },
        selectedPlantId = "sun_dynamo",
        turrets = (0 until GRID_ROWS).map { row ->
            // Level 1 equips rows 1 & 3; each yard upgrade adds more laser turrets across all 5 lanes!
            val active = when (yardTurretLvl) {
                1 -> row == 1 || row == 3
                2 -> row == 0 || row == 2 || row == 4
                3 -> row != 0
                else -> true
            }
            YardTurret(row = row, ready = active)
        },
        yardFenceLevel = yardFenceLvl,
        yardFrostLevel = yardFrostLvl,
        yardSolarLevel = yardSolarLvl,
        yardMagnetLevel = yardMagnetLvl,
        yardTurretLevel = yardTurretLvl,
    )
        private set

    init {
        buildSpawnSchedule()
    }

    private fun buildSpawnSchedule() {
        spawnQueue.clear()
        when (config.mode) {
            BattleMode.LAB -> {
                config.labEntries.forEach { entry ->
                    repeat(entry.count.toInt().coerceIn(1, 12)) { idx ->
                        spawnQueue.add(
                            PendingSpawn(
                                spawnTime = 1.5f + entry.delaySec.toFloat() + idx * 1.4f,
                                zombieId = entry.zombieType,
                                row = entry.lane.toInt().coerceIn(0, GRID_ROWS - 1),
                                speedMult = entry.speedMult.toFloat().coerceIn(0.5f, 2.5f),
                            )
                        )
                    }
                }
            }
            BattleMode.CAMPAIGN -> {
                val stage = config.stage ?: GameCatalog.stageByNumber(1)
                val waves = stage.totalWaves
                var t = 4.0f
                for (w in 1..waves) {
                    val isFinal = w == waves
                    val count = (2 + w * 2 + stage.stageNumber / 3).coerceAtMost(11)
                    for (i in 0 until count) {
                        val pickFlying = Random.nextFloat() < (stage.flyingWaveIntensity * mapDef.flyingRateBonus).coerceAtMost(0.75f)
                        val pool = stage.allowedZombies.filter { zId ->
                            val z = GameCatalog.zombieById(zId)
                            if (pickFlying) z.isFlying && (!z.isBoss || isFinal) else !z.isFlying
                        }.ifEmpty { stage.allowedZombies }
                        val chosen = if (isFinal && i == count - 1 && stage.allowedZombies.contains("airship_boss")) {
                            "airship_boss"
                        } else {
                            pool.random()
                        }
                        spawnQueue.add(
                            PendingSpawn(
                                spawnTime = t + i * (if (isFinal) 1.5f else 2.2f),
                                zombieId = chosen,
                                row = Random.nextInt(GRID_ROWS),
                            )
                        )
                    }
                    t += 12.0f
                }
            }
            BattleMode.ENDLESS -> scheduleEndlessWave(1, 4.0f)
        }
        spawnQueue.sortBy { it.spawnTime }
    }

    private fun scheduleEndlessWave(wave: Int, startTime: Float) {
        val count = (4 + wave * 2).coerceAtMost(18)
        for (i in 0 until count) {
            val pool = when {
                wave <= 2 -> listOf("walker_imp", "balloon_raider", "cone_scout")
                wave <= 5 -> listOf("walker_imp", "cone_scout", "balloon_raider", "jetpack_baron", "storm_glider")
                else -> GameCatalog.zombies.map { it.id }
            }
            val chosen = if (wave % 4 == 0 && i == count - 1) "airship_boss" else pool.random()
            spawnQueue.add(
                PendingSpawn(
                    spawnTime = startTime + i * (1.8f - (wave * 0.06f)).coerceAtLeast(0.7f),
                    zombieId = chosen,
                    row = Random.nextInt(GRID_ROWS),
                    speedMult = 1f + (wave - 1) * 0.04f,
                )
            )
        }
    }

    fun selectPlant(plantId: String) {
        if (state.phase != BattlePhase.PLAYING) return
        onSfx(SfxType.UI_TAP)
        state = state.copy(selectedPlantId = plantId, shovelActive = false)
    }

    fun toggleShovel() {
        if (state.phase != BattlePhase.PLAYING) return
        onSfx(SfxType.UI_TAP)
        state = state.copy(shovelActive = !state.shovelActive)
    }

    fun toggleSpeed() {
        onSfx(SfxType.UI_TAP)
        state = state.copy(speedMult = if (state.speedMult < 1.5f) 2f else 1f)
    }

    fun togglePause() {
        onSfx(SfxType.UI_TAP)
        state = when (state.phase) {
            BattlePhase.PAUSED -> state.copy(phase = prePausePhase)
            BattlePhase.PLAYING -> {
                prePausePhase = BattlePhase.PLAYING
                state.copy(phase = BattlePhase.PAUSED)
            }
            else -> state
        }
    }

    fun skipIntro() {
        if (state.phase in listOf(
                BattlePhase.INTRO_SWEEP,
                BattlePhase.COUNTDOWN_READY,
                BattlePhase.COUNTDOWN_SET,
                BattlePhase.COUNTDOWN_CLASH
            )
        ) {
            state = state.copy(phase = BattlePhase.PLAYING, introProgress = 1f)
            onSfx(SfxType.WAVE_HORN)
        }
    }

    fun handleCellTap(row: Int, col: Int) {
        if (state.phase != BattlePhase.PLAYING) return
        if (row !in 0 until GRID_ROWS || col !in 0 until GRID_COLS) return

        // Check nearby sun orb first for effortless tapping
        collectSunNear(col + 0.5f, row + 0.5f, radius = 1.2f)

        val existing = state.plants.firstOrNull { it.row == row && it.col == col }
        if (state.shovelActive) {
            if (existing != null) {
                val refund = GameCatalog.plantById(existing.plantId).sunCost / 2
                onSfx(SfxType.PLANT)
                state = state.copy(
                    plants = state.plants.filterNot { it.uid == existing.uid },
                    sun = state.sun + refund,
                    shovelActive = false,
                    floatingTexts = state.floatingTexts + FloatingText(
                        col + 0.5f, row + 0.4f, "+$refund", Color(0xFFFFB703), 0.9f, 0.9f
                    )
                )
            }
            return
        }

        val pId = state.selectedPlantId ?: return
        if (existing != null) return
        val def = GameCatalog.plantById(pId)
        val cd = state.deckCooldowns[pId] ?: 0f
        if (state.sun < def.sunCost || cd > 0f) return

        val level = (config.plantLevels[pId] ?: 1).coerceIn(1, 5)
        val vTier = (config.plantVisualTiers[pId] ?: level).coerceIn(1, level)
        val hp = def.hpAt(level)
        val mapCdFactor = if (config.mapId == "volcano") 0.82f else 1f
        val newPlant = PlantEntity(
            uid = nextUid++,
            plantId = pId,
            row = row,
            col = col,
            hp = hp,
            maxHp = hp,
            level = level,
            visualTier = vTier,
            cooldown = 0.3f,
        )
        onSfx(SfxType.PLANT)
        val burst = List(8) {
            val ang = Random.nextFloat() * 6.28f
            ParticleFx(
                x = col + 0.5f,
                y = row + 0.55f,
                vx = kotlin.math.cos(ang) * 1.4f,
                vy = kotlin.math.sin(ang) * 1.1f - 0.5f,
                life = 0.45f,
                maxLife = 0.45f,
                radius = 0.08f,
                color = def.accentColor,
            )
        }
        state = state.copy(
            sun = state.sun - def.sunCost,
            plants = state.plants + newPlant,
            deckCooldowns = state.deckCooldowns + (pId to def.cooldownSec * mapCdFactor),
            plantsPlanted = state.plantsPlanted + 1,
            particles = state.particles + burst,
        )
    }

    fun collectSunNear(tx: Float, ty: Float, radius: Float = 0.95f): Boolean {
        val hit = state.sunOrbs.filter {
            val dx = it.x - tx
            val dy = it.y - ty
            dx * dx + dy * dy <= radius * radius
        }
        if (hit.isEmpty()) return false
        val total = hit.sumOf { it.value }
        onSfx(SfxType.SUN_COLLECT)
        val texts = hit.map {
            FloatingText(it.x, it.y, "+${it.value}", Color(0xFFFFD166), 0.85f, 0.85f)
        }
        state = state.copy(
            sun = state.sun + total,
            sunCollected = state.sunCollected + total,
            sunOrbs = state.sunOrbs.filterNot { orb -> hit.any { it.uid == orb.uid } },
            floatingTexts = state.floatingTexts + texts,
        )
        return true
    }

    fun triggerSolarOverdrive() {
        if (state.phase != BattlePhase.PLAYING || state.ultimateCharge < 100f) return
        onSfx(SfxType.TURRET_SWEEP)
        val newLasers = (0 until GRID_ROWS).map { r ->
            LaserBeamEffect(
                uid = nextUid++,
                row = r,
                startCol = 0f,
                endX = 9.6f,
                life = 0.55f,
                maxLife = 0.55f,
                color = Color(0xFF00F5D4),
                isTurret = true,
            )
        }
        var kills = 0
        var flyKills = 0
        var laserKillAdd = 0
        val newZombies = mutableListOf<ZombieEntity>()
        val newParticles = mutableListOf<ParticleFx>()
        state.zombies.forEach { z ->
            val nextHp = z.hp - 165f
            if (nextHp <= 0f) {
                kills++
                laserKillAdd++
                if (z.isFlying) flyKills++
                newParticles += explosionParticles(z.x, z.row + if (z.isFlying) 0.1f else 0.5f, Color(0xFF00F5D4))
            } else {
                newZombies.add(z.copy(hp = nextHp, hitFlash = 0.25f, freezeTimer = 1.8f))
            }
        }
        state = state.copy(
            ultimateCharge = 0f,
            lasers = state.lasers + newLasers,
            zombies = newZombies,
            particles = state.particles + newParticles,
            defeatedTotal = state.defeatedTotal + kills,
            defeatedFlying = state.defeatedFlying + flyKills,
            laserKills = state.laserKills + laserKillAdd,
            score = state.score + kills * 40,
            shakeIntensity = 1.0f,
            floatingTexts = state.floatingTexts + FloatingText(4.5f, 2.2f, "SIÊU TIA TERRA!", Color(0xFF00F5D4), 1.3f, 1.3f),
        )
    }

    fun missionDelta(): MissionProgressDelta = MissionProgressDelta(
        defeatedTotal = state.defeatedTotal,
        defeatedFlying = state.defeatedFlying,
        laserKills = state.laserKills,
        plantsPlanted = state.plantsPlanted,
        sunCollected = state.sunCollected,
        labCompleted = if (config.mode == BattleMode.LAB) 1 else 0,
        stagesWon = if (state.phase == BattlePhase.VICTORY && config.mode == BattleMode.CAMPAIGN) 1 else 0,
    )

    fun tick(rawDt: Float) {
        val dt = rawDt.coerceIn(0f, 0.05f)
        when (state.phase) {
            BattlePhase.INTRO_SWEEP -> {
                phaseTimer += dt
                val p = (phaseTimer / 1.55f).coerceIn(0f, 1f)
                state = state.copy(introProgress = p)
                if (phaseTimer >= 1.55f) {
                    phaseTimer = 0f
                    onSfx(SfxType.UI_TAP)
                    state = state.copy(phase = BattlePhase.COUNTDOWN_READY, introProgress = 1f)
                }
                return
            }
            BattlePhase.COUNTDOWN_READY -> {
                phaseTimer += dt
                if (phaseTimer >= 0.55f) {
                    phaseTimer = 0f
                    onSfx(SfxType.UI_TAP)
                    state = state.copy(phase = BattlePhase.COUNTDOWN_SET)
                }
                return
            }
            BattlePhase.COUNTDOWN_SET -> {
                phaseTimer += dt
                if (phaseTimer >= 0.55f) {
                    phaseTimer = 0f
                    onSfx(SfxType.WAVE_HORN)
                    state = state.copy(phase = BattlePhase.COUNTDOWN_CLASH)
                }
                return
            }
            BattlePhase.COUNTDOWN_CLASH -> {
                phaseTimer += dt
                if (phaseTimer >= 0.65f) {
                    phaseTimer = 0f
                    state = state.copy(phase = BattlePhase.PLAYING)
                }
                return
            }
            BattlePhase.PAUSED, BattlePhase.VICTORY, BattlePhase.DEFEAT -> return
            BattlePhase.PLAYING -> Unit
        }

        val simDt = dt * state.speedMult
        val gTime = state.gameTime + simDt
        var sun = state.sun
        var sunCollected = state.sunCollected
        var score = state.score
        var charge = (state.ultimateCharge + simDt * 3.8f).coerceAtMost(100f)
        var killedTotal = state.defeatedTotal
        var killedFlying = state.defeatedFlying
        var killedLaser = state.laserKills
        var shake = max(0f, state.shakeIntensity - simDt * 3.2f)
        var bannerTimer = max(0f, state.hugeWaveBannerTimer - simDt)

        val cds = state.deckCooldowns.mapValues { (_, v) -> max(0f, v - simDt) }
        val plants = state.plants.toMutableList()
        val zombies = state.zombies.toMutableList()
        val projs = state.projectiles.toMutableList()
        val lasers = state.lasers.mapNotNull {
            val nl = it.life - simDt
            if (nl > 0f) it.copy(life = nl) else null
        }.toMutableList()
        val orbs = state.sunOrbs.toMutableList()
        val particles = state.particles.mapNotNull {
            val nl = it.life - simDt
            if (nl > 0f) it.copy(x = it.x + it.vx * simDt, y = it.y + it.vy * simDt, life = nl) else null
        }.toMutableList()
        val floatTexts = state.floatingTexts.mapNotNull {
            val nl = it.life - simDt
            if (nl > 0f) it.copy(y = it.y - 0.55f * simDt, life = nl) else null
        }.toMutableList()
        val turrets = state.turrets.toMutableList()

        // Sky sun spawn (boosted by Meadow map & Yard Solar upgrade)
        nextSkySunTimer -= simDt
        if (nextSkySunTimer <= 0f) {
            val interval = (6.8f - (yardSolarLvl - 1) * 0.7f) * (if (config.mapId == "meadow") 0.82f else 1f)
            nextSkySunTimer = interval.coerceAtLeast(3.0f)
            orbs.add(
                SunOrb(
                    uid = nextUid++,
                    x = 0.8f + Random.nextFloat() * 7.2f,
                    y = -0.3f,
                    targetY = 0.6f + Random.nextFloat() * 3.8f,
                    value = 25 + (yardSolarLvl - 1) * 5,
                )
            )
        }

        // Update sun orbs (with Yard Magnet auto-collect!)
        val autoMagnetDelay = (6.5f - yardMagnetLvl * 1.1f).coerceAtLeast(0.9f)
        val orbIt = orbs.listIterator()
        while (orbIt.hasNext()) {
            val o = orbIt.next()
            val age = o.age + simDt
            val ny = if (o.y < o.targetY) (o.y + 1.35f * simDt).coerceAtMost(o.targetY) else o.y
            if (age >= autoMagnetDelay) {
                sun += o.value
                sunCollected += o.value
                floatTexts.add(FloatingText(o.x, ny, "+${o.value}", Color(0xFFFFD166), 0.75f, 0.75f))
                orbIt.remove()
            } else {
                orbIt.set(o.copy(y = ny, age = age))
            }
        }

        // Spawn zombies
        val dueSpawns = spawnQueue.filter { it.spawnTime <= gTime }
        if (dueSpawns.isNotEmpty()) {
            spawnQueue.removeAll(dueSpawns.toSet())
            dueSpawns.forEach { sp ->
                val zDef = GameCatalog.zombieById(sp.zombieId)
                val zLvl = (config.zombieLevels[sp.zombieId] ?: 1).coerceIn(1, 5)
                val hp = zDef.hpAt(zLvl) * (if (config.mode == BattleMode.ENDLESS) 1f + state.currentWave * 0.08f else 1f)
                if (zDef.isFlying) onSfx(SfxType.WING_WHOOSH)
                zombies.add(
                    ZombieEntity(
                        uid = nextUid++,
                        zombieId = zDef.id,
                        row = sp.row,
                        x = 9.3f,
                        hp = hp,
                        maxHp = hp,
                        speed = zDef.baseSpeed * sp.speedMult,
                        dps = zDef.dpsAt(zLvl),
                        isFlying = zDef.isFlying,
                        isBoss = zDef.isBoss,
                        level = zLvl,
                    )
                )
            }
        }

        // Endless next wave scheduling
        if (config.mode == BattleMode.ENDLESS && spawnQueue.isEmpty()) {
            endlessWaveTimer += simDt
            if (endlessWaveTimer >= 3.5f && zombies.size <= 3) {
                endlessWaveTimer = 0f
                val nextW = state.currentWave + 1
                state = state.copy(currentWave = nextW)
                scheduleEndlessWave(nextW, gTime + 1.5f)
                bannerTimer = 2.2f
                onSfx(SfxType.WAVE_HORN)
            }
        }

        val currentWaveEst = when (config.mode) {
            BattleMode.CAMPAIGN -> ((gTime / 12f).toInt() + 1).coerceIn(1, state.totalWaves)
            BattleMode.ENDLESS -> state.currentWave
            BattleMode.LAB -> 1
        }
        val isHuge = (config.mode == BattleMode.CAMPAIGN && currentWaveEst == state.totalWaves) ||
            zombies.any { it.isBoss }
        if (isHuge && !lastHugeWaveFlag) {
            bannerTimer = 2.6f
            onSfx(SfxType.WAVE_HORN)
        }
        if (isHuge != lastHugeWaveFlag) {
            lastHugeWaveFlag = isHuge
            onHugeWaveChanged(isHuge)
        }

        // Update plants & attacks
        for (i in plants.indices) {
            val p = plants[i]
            val def = GameCatalog.plantById(p.plantId)
            val fireCd = p.cooldown - simDt
            val recoil = max(0f, p.attackRecoil - simDt * 4.5f)
            val flash = max(0f, p.hitFlash - simDt * 4f)
            val anim = p.animPhase + simDt * 4.5f
            var chargeGlow = max(0f, p.chargeGlow - simDt * 2.5f)

            if (def.isSunProducer) {
                if (fireCd <= 0f) {
                    val value = 25 + (p.level - 1) * 10
                    orbs.add(
                        SunOrb(
                            uid = nextUid++,
                            x = p.col + 0.5f + (Random.nextFloat() - 0.5f) * 0.3f,
                            y = p.row + 0.35f,
                            targetY = p.row + 0.65f,
                            value = value,
                        )
                    )
                    onSfx(SfxType.SUN_COLLECT)
                    plants[i] = p.copy(
                        cooldown = def.fireRateAt(p.level),
                        animPhase = anim,
                        attackRecoil = 0.8f,
                        chargeGlow = 1f,
                        hitFlash = flash,
                    )
                } else {
                    plants[i] = p.copy(
                        cooldown = fireCd,
                        animPhase = anim,
                        attackRecoil = recoil,
                        chargeGlow = if (fireCd < 0.8f) 1f - fireCd / 0.8f else chargeGlow,
                        hitFlash = flash,
                    )
                }
                continue
            }

            if (def.isWall) {
                plants[i] = p.copy(animPhase = anim, hitFlash = flash, attackRecoil = recoil)
                continue
            }

            // Look for matching target in the same lane (respecting ground vs flying!)
            val hasTarget = zombies.any { z ->
                z.row == p.row && z.x > p.col - 0.1f && z.x <= 9.6f && when (def.targetLayer) {
                    TargetLayer.GROUND -> !z.isFlying
                    TargetLayer.AIR -> z.isFlying
                    TargetLayer.BOTH -> true
                }
            }

            if (hasTarget && fireCd <= 0f) {
                val dmg = def.damageAt(p.level)
                if (def.isLaser) {
                    // Piercing laser beam hits EVERY zombie in the lane (ground + air!)
                    onSfx(if (def.isChrono) SfxType.CHRONO_ZAP else SfxType.LASER_FIRE)
                    lasers.add(
                        LaserBeamEffect(
                            uid = nextUid++,
                            row = p.row,
                            startCol = p.col + 0.68f,
                            endX = 9.5f,
                            life = if (def.isChrono) 0.32f else 0.22f,
                            maxLife = if (def.isChrono) 0.32f else 0.22f,
                            color = def.accentColor,
                            isChrono = def.isChrono,
                        )
                    )
                    val zIt = zombies.listIterator()
                    while (zIt.hasNext()) {
                        val z = zIt.next()
                        if (z.row == p.row && z.x > p.col) {
                            val nextHp = z.hp - dmg
                            particles += impactParticles(z.x, z.row + if (z.isFlying) 0.15f else 0.5f, def.accentColor, 3)
                            if (nextHp <= 0f) {
                                killedTotal++
                                killedLaser++
                                if (z.isFlying) killedFlying++
                                score += if (z.isBoss) 300 else 25
                                charge = (charge + (if (z.isBoss) 20f else 5.5f)).coerceAtMost(100f)
                                onSfx(SfxType.ZOMBIE_POP)
                                particles += explosionParticles(z.x, z.row + if (z.isFlying) 0.15f else 0.5f, def.accentColor)
                                floatTexts.add(FloatingText(z.x, z.row + 0.3f, "-${dmg.toInt()}", def.accentColor, 0.7f, 0.7f))
                                zIt.remove()
                            } else {
                                zIt.set(
                                    z.copy(
                                        hp = nextHp,
                                        hitFlash = 0.22f,
                                        freezeTimer = if (def.isChrono) max(z.freezeTimer, 1.35f + p.level * 0.2f) else z.freezeTimer,
                                    )
                                )
                            }
                        }
                    }
                    chargeGlow = 1f
                } else {
                    // Projectile plant
                    val isAirShot = def.targetLayer == TargetLayer.AIR ||
                        (def.targetLayer == TargetLayer.BOTH && zombies.any { it.row == p.row && it.isFlying })
                    val count = if (p.plantId == "volt_repeater" && p.level >= 3) 2 else 1
                    repeat(count) { idx ->
                        projs.add(
                            ProjectileEntity(
                                uid = nextUid++,
                                kind = when {
                                    def.isSplash && def.targetLayer == TargetLayer.AIR -> "flak"
                                    def.isSplash -> "plasma"
                                    def.isSlow -> "frost"
                                    else -> "volt"
                                },
                                row = p.row,
                                x = p.col + 0.65f + idx * 0.22f,
                                yOffset = if (isAirShot) -0.45f else 0f,
                                vx = if (def.isSplash) 4.4f else 5.8f,
                                damage = dmg,
                                targetLayer = def.targetLayer,
                                splashRadius = if (def.isSplash) 1.15f else 0f,
                                isSlow = def.isSlow,
                                color = def.accentColor,
                            )
                        )
                    }
                    onSfx(
                        when {
                            def.isSplash -> SfxType.FLAK_BOOM
                            else -> SfxType.VOLT_SHOT
                        }
                    )
                }
                plants[i] = p.copy(
                    cooldown = def.fireRateAt(p.level),
                    animPhase = anim,
                    attackRecoil = 1f,
                    chargeGlow = chargeGlow,
                    hitFlash = flash,
                )
            } else {
                plants[i] = p.copy(
                    cooldown = max(0f, fireCd),
                    animPhase = anim,
                    attackRecoil = recoil,
                    chargeGlow = if (hasTarget && def.isLaser) (1f - (fireCd / def.fireRateAt(p.level)).coerceIn(0f, 1f)) else chargeGlow,
                    hitFlash = flash,
                )
            }
        }

        // Update projectiles & collisions
        val projIt = projs.listIterator()
        while (projIt.hasNext()) {
            val pr = projIt.next()
            val nx = pr.x + pr.vx * simDt
            if (nx > 9.6f) {
                projIt.remove()
                continue
            }
            val hitIdx = zombies.indexOfFirst { z ->
                z.row == pr.row && abs(z.x - nx) < 0.42f && when (pr.targetLayer) {
                    TargetLayer.GROUND -> !z.isFlying
                    TargetLayer.AIR -> z.isFlying
                    TargetLayer.BOTH -> true
                }
            }
            if (hitIdx >= 0) {
                if (pr.splashRadius > 0f) {
                    onSfx(if (pr.kind == "plasma") SfxType.PLASMA_BOOM else SfxType.FLAK_BOOM)
                    val zIt = zombies.listIterator()
                    while (zIt.hasNext()) {
                        val z = zIt.next()
                        if (z.row == pr.row && abs(z.x - nx) <= pr.splashRadius) {
                            val nextHp = z.hp - pr.damage
                            if (nextHp <= 0f) {
                                killedTotal++
                                if (z.isFlying) killedFlying++
                                score += if (z.isBoss) 300 else 20
                                charge = (charge + 4.5f).coerceAtMost(100f)
                                particles += explosionParticles(z.x, z.row + if (z.isFlying) 0.12f else 0.5f, pr.color)
                                zIt.remove()
                            } else {
                                zIt.set(z.copy(hp = nextHp, hitFlash = 0.2f))
                            }
                        }
                    }
                    particles += explosionParticles(nx, pr.row + if (pr.yOffset < 0f) 0.12f else 0.5f, pr.color)
                } else {
                    val z = zombies[hitIdx]
                    val nextHp = z.hp - pr.damage
                    particles += impactParticles(nx, pr.row + if (z.isFlying) 0.15f else 0.5f, pr.color, 4)
                    if (nextHp <= 0f) {
                        killedTotal++
                        if (z.isFlying) killedFlying++
                        score += if (z.isBoss) 300 else 20
                        charge = (charge + 4f).coerceAtMost(100f)
                        onSfx(SfxType.ZOMBIE_POP)
                        particles += explosionParticles(z.x, z.row + if (z.isFlying) 0.15f else 0.5f, pr.color)
                        zombies.removeAt(hitIdx)
                    } else {
                        zombies[hitIdx] = z.copy(
                            hp = nextHp,
                            hitFlash = 0.2f,
                            slowTimer = if (pr.isSlow) 3.2f else z.slowTimer,
                        )
                    }
                }
                projIt.remove()
            } else {
                projIt.set(pr.copy(x = nx))
            }
        }

        // Update zombies + Yard Frost Grid + Yard Fence + Yard Laser Turrets
        val gridSlowFactor = 1f - (yardFrostLvl - 1) * 0.08f
        var breached = false
        val zIt = zombies.listIterator()
        while (zIt.hasNext()) {
            var z = zIt.next()
            val anim = z.animPhase + simDt * (if (z.isFlying) 9.5f else 5.2f)
            val hitFlash = max(0f, z.hitFlash - simDt * 4f)
            val slowT = max(0f, z.slowTimer - simDt)
            val freezeT = max(0f, z.freezeTimer - simDt)

            val speedScale = when {
                freezeT > 0f -> 0.05f
                slowT > 0f -> 0.52f * gridSlowFactor
                else -> gridSlowFactor
            }

            // Flying zombies glide OVER ground plants!
            val blockingIdx = if (z.isFlying) -1 else plants.indexOfFirst { p ->
                p.row == z.row && z.x >= p.col + 0.15f && z.x <= p.col + 0.85f
            }

            if (blockingIdx >= 0) {
                val p = plants[blockingIdx]
                val pDef = GameCatalog.plantById(p.plantId)
                val nextPlantHp = p.hp - z.dps * simDt
                // Shield Root reflects thorn damage!
                if (pDef.isWall) {
                    z = z.copy(hp = z.hp - (8f + p.level * 5f) * simDt)
                }
                if (nextPlantHp <= 0f) {
                    plants.removeAt(blockingIdx)
                    particles += explosionParticles(p.col + 0.5f, p.row + 0.5f, pDef.accentColor)
                } else {
                    plants[blockingIdx] = p.copy(hp = nextPlantHp, hitFlash = 0.2f)
                }
                z = z.copy(animPhase = anim, hitFlash = hitFlash, slowTimer = slowT, freezeTimer = freezeT, attacking = true)
            } else {
                val nx = z.x - z.speed * speedScale * simDt
                // Yard energy fence damages zombies approaching the house
                if (nx < 0.75f && yardFenceLvl >= 1) {
                    val fenceDps = 6f + (yardFenceLvl - 1) * 14f
                    z = z.copy(hp = z.hp - fenceDps * simDt)
                }
                z = z.copy(x = nx, animPhase = anim, hitFlash = hitFlash, slowTimer = slowT, freezeTimer = freezeT, attacking = false)
            }

            if (z.hp <= 0f) {
                killedTotal++
                if (z.isFlying) killedFlying++
                score += if (z.isBoss) 300 else 20
                particles += explosionParticles(z.x, z.row + if (z.isFlying) 0.15f else 0.5f, Color(0xFFFFB703))
                zIt.remove()
                continue
            }

            // Yard Laser Turret defense trigger!
            if (z.x <= 0.18f) {
                val turret = turrets.getOrNull(z.row)
                if (turret != null && turret.ready) {
                    turrets[z.row] = turret.copy(ready = false, firingTimer = 0.6f)
                    onSfx(SfxType.TURRET_SWEEP)
                    shake = 0.85f
                    lasers.add(
                        LaserBeamEffect(
                            uid = nextUid++,
                            row = z.row,
                            startCol = -0.1f,
                            endX = 9.5f,
                            life = 0.55f,
                            maxLife = 0.55f,
                            color = Color(0xFFFFB703),
                            isTurret = true,
                        )
                    )
                    // Wipe the entire lane (both ground and flying)!
                    zombies.forEachIndexed { idx, other ->
                        if (other.row == z.row) {
                            zombies[idx] = other.copy(hp = 0f)
                        }
                    }
                    floatTexts.add(FloatingText(2.5f, z.row + 0.4f, "PHÁO SÂN!", Color(0xFFFFB703), 1.0f, 1.0f))
                    zIt.set(z.copy(hp = 0f))
                    continue
                } else {
                    breached = true
                }
            }
            zIt.set(z)
        }

        // Remove any zombies cleared by yard turret
        val clearedByTurret = zombies.filter { it.hp <= 0f }
        if (clearedByTurret.isNotEmpty()) {
            killedTotal += clearedByTurret.size
            killedLaser += clearedByTurret.size
            killedFlying += clearedByTurret.count { it.isFlying }
            clearedByTurret.forEach {
                particles += explosionParticles(it.x, it.row + if (it.isFlying) 0.15f else 0.5f, Color(0xFFFFB703))
            }
            zombies.removeAll { it.hp <= 0f }
        }

        // Update turret fire glow timers
        for (r in turrets.indices) {
            if (turrets[r].firingTimer > 0f) {
                turrets[r] = turrets[r].copy(firingTimer = max(0f, turrets[r].firingTimer - simDt))
            }
        }

        var nextPhase = state.phase
        var rewardCoins = state.rewardCoins
        var rewardGems = state.rewardGems
        if (breached) {
            nextPhase = BattlePhase.DEFEAT
            rewardCoins = (score / 10).coerceAtLeast(30)
            rewardGems = 0
            onSfx(SfxType.DEFEAT)
        } else if (config.mode != BattleMode.ENDLESS && spawnQueue.isEmpty() && zombies.isEmpty()) {
            nextPhase = BattlePhase.VICTORY
            rewardCoins = when (config.mode) {
                BattleMode.CAMPAIGN -> config.stage?.rewardCoins ?: 200
                BattleMode.LAB -> 120 + (killedTotal * 6)
                BattleMode.ENDLESS -> score / 5
            }
            rewardGems = when (config.mode) {
                BattleMode.CAMPAIGN -> config.stage?.rewardGems ?: 8
                BattleMode.LAB -> 5
                BattleMode.ENDLESS -> state.currentWave * 2
            }
            onSfx(SfxType.VICTORY)
        }

        state = state.copy(
            phase = nextPhase,
            sun = sun,
            score = score,
            currentWave = currentWaveEst,
            gameTime = gTime,
            ultimateCharge = charge,
            deckCooldowns = cds,
            plants = plants,
            zombies = zombies,
            projectiles = projs,
            lasers = lasers,
            sunOrbs = orbs,
            particles = particles,
            floatingTexts = floatTexts,
            turrets = turrets,
            hugeWaveBannerTimer = bannerTimer,
            shakeIntensity = shake,
            defeatedTotal = killedTotal,
            defeatedFlying = killedFlying,
            laserKills = killedLaser,
            sunCollected = sunCollected,
            rewardCoins = rewardCoins,
            rewardGems = rewardGems,
        )
    }

    private fun impactParticles(x: Float, y: Float, color: Color, count: Int): List<ParticleFx> =
        List(count) {
            val ang = Random.nextFloat() * 6.28f
            val spd = 0.6f + Random.nextFloat() * 1.4f
            ParticleFx(
                x = x,
                y = y,
                vx = kotlin.math.cos(ang) * spd,
                vy = kotlin.math.sin(ang) * spd,
                life = 0.28f,
                maxLife = 0.28f,
                radius = 0.06f + Random.nextFloat() * 0.04f,
                color = color,
            )
        }

    private fun explosionParticles(x: Float, y: Float, color: Color): List<ParticleFx> =
        List(12) {
            val ang = Random.nextFloat() * 6.28f
            val spd = 0.8f + Random.nextFloat() * 2.4f
            ParticleFx(
                x = x,
                y = y,
                vx = kotlin.math.cos(ang) * spd,
                vy = kotlin.math.sin(ang) * spd - 0.3f,
                life = 0.45f + Random.nextFloat() * 0.2f,
                maxLife = 0.65f,
                radius = 0.08f + Random.nextFloat() * 0.06f,
                color = if (it % 2 == 0) color else Color.White,
            )
        }
}
