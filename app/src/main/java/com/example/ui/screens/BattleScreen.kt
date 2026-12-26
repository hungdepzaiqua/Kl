package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Construction
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.audio.AdaptiveAudioEngine
import com.example.audio.SfxType
import com.example.game.BattleConfig
import com.example.game.BattleMode
import com.example.game.BattlePhase
import com.example.game.GRID_COLS
import com.example.game.GRID_ROWS
import com.example.game.GameSimulation
import com.example.game.drawPlantSprite
import com.example.game.drawSunOrb
import com.example.game.drawYardTurret
import com.example.game.drawZombieSprite
import com.example.model.GameCatalog
import com.example.model.MissionProgressDelta
import com.example.ui.components.ComicButton
import com.example.ui.theme.DangerRed
import com.example.ui.theme.InkOutline
import com.example.ui.theme.LaserCyan
import com.example.ui.theme.MeadowGreen
import com.example.ui.theme.SunGold
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun BattleScreen(
    config: BattleConfig,
    audio: AdaptiveAudioEngine,
    onExit: () -> Unit,
    onRecordResult: (coins: Int, gems: Int, stageCleared: Int?, endlessWave: Int?, delta: MissionProgressDelta) -> Unit,
) {
    val mapDef = remember(config.mapId) { GameCatalog.mapById(config.mapId) }
    val sim = remember(config) {
        GameSimulation(
            config = config,
            onSfx = { audio.playSfx(it) },
            onHugeWaveChanged = { intense -> audio.setMapTheme(config.mapId, intense) },
        )
    }
    var frameTick by remember { mutableIntStateOf(0) }
    var rewardSent by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(config.mapId) {
        audio.setMapTheme(config.mapId, intense = false)
        try { focusRequester.requestFocus() } catch (_: Exception) { }
    }

    LaunchedEffect(sim) {
        var lastNs = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNs != 0L) {
                    val dt = (now - lastNs) / 1_000_000_000f
                    sim.tick(dt)
                    frameTick++
                }
                lastNs = now
            }
        }
    }

    // Read state tied to frameTick
    val ui = frameTick.let { sim.state }

    LaunchedEffect(ui.phase) {
        if ((ui.phase == BattlePhase.VICTORY || ui.phase == BattlePhase.DEFEAT) && !rewardSent) {
            rewardSent = true
            val stageCleared = if (ui.phase == BattlePhase.VICTORY && config.mode == BattleMode.CAMPAIGN) config.stage?.stageNumber else null
            val endlessWave = if (config.mode == BattleMode.ENDLESS) ui.currentWave else null
            onRecordResult(ui.rewardCoins, ui.rewardGems, stageCleared, endlessWave, sim.missionDelta())
        }
    }

    BackHandler { onExit() }

    val previewPainter = if (LocalInspectionMode.current) painterResource(mapDef.bgResId) else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(focusRequester)
            .focusable()
            .onKeyEvent { ev ->
                if (ev.type == KeyEventType.KeyDown) {
                    when (ev.key) {
                        Key.One -> { sim.selectPlant(GameCatalog.plants[0].id); true }
                        Key.Two -> { sim.selectPlant(GameCatalog.plants[1].id); true }
                        Key.Three -> { sim.selectPlant(GameCatalog.plants[2].id); true }
                        Key.Four -> { sim.selectPlant(GameCatalog.plants[3].id); true }
                        Key.Five -> { sim.selectPlant(GameCatalog.plants[4].id); true }
                        Key.Six -> { sim.selectPlant(GameCatalog.plants[5].id); true }
                        Key.Seven -> { sim.selectPlant(GameCatalog.plants[6].id); true }
                        Key.Eight -> { sim.selectPlant(GameCatalog.plants[7].id); true }
                        Key.Spacebar -> { sim.togglePause(); true }
                        Key.F -> { sim.toggleSpeed(); true }
                        Key.S -> { sim.toggleShovel(); true }
                        else -> false
                    }
                } else false
            }
            .background(
                Brush.verticalGradient(listOf(mapDef.skyTop, mapDef.skyBottom))
            )
    ) {
        AsyncImage(
            model = mapDef.bgResId,
            contentDescription = mapDef.name,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .align(Alignment.TopCenter),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            // Top Battle HUD
            Surface(
                color = Color(0xECFFF8EB),
                border = BorderStroke(2.dp, InkOutline),
                shape = RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onExit, modifier = Modifier.testTag("battle_back_button")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Thoát trận", tint = InkOutline)
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = SunGold,
                            border = BorderStroke(2.dp, InkOutline),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.WbSunny, contentDescription = "Mặt trời", tint = InkOutline, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("${ui.sun}", style = MaterialTheme.typography.titleMedium, color = InkOutline)
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(ui.stageTitle, style = MaterialTheme.typography.labelMedium, color = InkOutline, maxLines = 1)
                            Text(
                                text = "Đợt ${ui.currentWave}${if (config.mode == BattleMode.ENDLESS) "" else "/${ui.totalWaves}"} • Hạ ${ui.defeatedTotal} (Bay ${ui.defeatedFlying})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MeadowGreen,
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { sim.toggleSpeed() },
                            modifier = Modifier.testTag("battle_speed_button"),
                        ) {
                            Icon(
                                Icons.Rounded.FastForward,
                                contentDescription = "Tốc độ x1/x2",
                                tint = if (ui.speedMult > 1.5f) DangerRed else InkOutline,
                            )
                        }
                        IconButton(
                            onClick = { sim.togglePause() },
                            modifier = Modifier.testTag("battle_pause_button"),
                        ) {
                            Icon(
                                if (ui.phase == BattlePhase.PAUSED) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                contentDescription = "Tạm dừng",
                                tint = InkOutline,
                            )
                        }
                    }
                }
            }

            // Plant Deck + Ultimate + Shovel Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                LazyRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(end = 4.dp),
                ) {
                    itemsIndexed(GameCatalog.plants) { idx, plant ->
                        val selected = ui.selectedPlantId == plant.id && !ui.shovelActive
                        val cd = ui.deckCooldowns[plant.id] ?: 0f
                        val affordable = ui.sun >= plant.sunCost && cd <= 0f
                        val lvl = (config.plantLevels[plant.id] ?: 1).coerceIn(1, 5)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = when {
                                selected -> SunGold
                                affordable -> Color(0xF5FFF8EB)
                                else -> Color(0xCCBFB7A8)
                            },
                            border = BorderStroke(if (selected) 3.dp else 1.8.dp, if (selected) DangerRed else InkOutline),
                            modifier = Modifier
                                .width(72.dp)
                                .testTag("deck_${plant.id}")
                                .clickable { sim.selectPlant(plant.id) },
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box(modifier = Modifier.size(34.dp)) {
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        drawPlantSprite(
                                            plantId = plant.id,
                                            center = Offset(size.width / 2f, size.height * 0.56f),
                                            unit = size.minDimension * 0.85f,
                                            tier = lvl,
                                            animPhase = ui.gameTime * 2f + idx,
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = Color(0xCC1B231D),
                                        modifier = Modifier.align(Alignment.TopEnd),
                                    ) {
                                        Text(
                                            text = "C$lvl",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SunGold,
                                            modifier = Modifier.padding(horizontal = 3.dp),
                                        )
                                    }
                                }
                                Text(plant.shortName, style = MaterialTheme.typography.labelSmall, color = InkOutline, maxLines = 1)
                                Text(
                                    text = if (cd > 0f) "${cd.toInt() + 1}s" else "${plant.sunCost}☀",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (affordable) Color(0xFF1A6E33) else DangerRed,
                                )
                            }
                        }
                    }
                }
                // Shovel Button
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (ui.shovelActive) DangerRed else Color(0xF5FFF8EB),
                    border = BorderStroke(2.dp, InkOutline),
                    modifier = Modifier
                        .size(50.dp)
                        .testTag("battle_shovel_button")
                        .clickable { sim.toggleShovel() },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.Construction,
                            contentDescription = "Xẻng đào cây",
                            tint = if (ui.shovelActive) Color.White else InkOutline,
                        )
                    }
                }
                // Solar Overdrive Ultimate Button
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (ui.ultimateCharge >= 100f) LaserCyan else Color(0xCCF0EDE5),
                    border = BorderStroke(2.dp, InkOutline),
                    modifier = Modifier
                        .width(64.dp)
                        .height(50.dp)
                        .testTag("battle_ultimate_button")
                        .clickable(enabled = ui.ultimateCharge >= 100f) { sim.triggerSolarOverdrive() },
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(2.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Bolt,
                            contentDescription = "Siêu Tia Terra",
                            tint = if (ui.ultimateCharge >= 100f) Color.White else InkOutline,
                            modifier = Modifier.size(18.dp),
                        )
                        LinearProgressIndicator(
                            progress = { ui.ultimateCharge / 100f },
                            modifier = Modifier
                                .fillMaxWidth(0.8f)
                                .height(4.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = if (ui.ultimateCharge >= 100f) Color.White else LaserCyan,
                            trackColor = Color(0x44000000),
                        )
                    }
                }
            }

            // Dual-Layer 5×9 Battlefield Canvas!
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .border(3.dp, mapDef.borderColor, RoundedCornerShape(20.dp))
                    .testTag("battle_canvas_box")
                    .pointerInput(sim) {
                        detectTapGestures { pos ->
                            val cellW = size.width.toFloat() / (GRID_COLS + 0.8f)
                            val gridLeft = cellW * 0.72f
                            val cellH = size.height.toFloat() / GRID_ROWS
                            val tx = (pos.x - gridLeft) / cellW
                            val ty = pos.y / cellH
                            if (!sim.collectSunNear(tx, ty, radius = 0.85f)) {
                                val col = tx.toInt()
                                val row = ty.toInt()
                                sim.handleCellTap(row, col)
                            }
                        }
                    },
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val shakeX = if (ui.shakeIntensity > 0f) sin(ui.gameTime * 90f) * ui.shakeIntensity * 8f else 0f
                    val sweepShift = if (ui.phase == BattlePhase.INTRO_SWEEP) {
                        (1f - ui.introProgress) * size.width * 0.14f
                    } else 0f

                    val cellW = size.width / (GRID_COLS + 0.8f)
                    val gridLeft = cellW * 0.72f - sweepShift + shakeX
                    val cellH = size.height / GRID_ROWS
                    val unit = minOf(cellW, cellH)

                    // Checkerboard ground lawn tailored to each map
                    for (r in 0 until GRID_ROWS) {
                        for (c in 0 until GRID_COLS) {
                            val color = if ((r + c) % 2 == 0) mapDef.tileLight else mapDef.tileDark
                            drawRect(
                                color = color.copy(alpha = 0.92f),
                                topLeft = Offset(gridLeft + c * cellW, r * cellH),
                                size = Size(cellW + 1f, cellH + 1f),
                            )
                        }
                    }

                    // Yard Frost Grid shimmer when upgraded
                    if (ui.yardFrostLevel >= 2) {
                        drawRect(
                            color = Color(0xFF72EFDD).copy(alpha = 0.08f + (ui.yardFrostLevel - 1) * 0.03f),
                            topLeft = Offset(gridLeft, 0f),
                            size = Size(cellW * GRID_COLS, size.height),
                        )
                    }

                    // Yard Energy Fence glow along the left house border!
                    val fenceAlpha = (0.28f + ui.yardFenceLevel * 0.12f).coerceAtMost(0.9f)
                    drawLine(
                        color = Color(0xFF00F5D4).copy(alpha = fenceAlpha),
                        start = Offset(gridLeft + 3f, 0f),
                        end = Offset(gridLeft + 3f, size.height),
                        strokeWidth = 4.dp.toPx(),
                    )

                    // Weather atmosphere accents
                    if (mapDef.weatherKind == "embers") {
                        for (i in 0..8) {
                            val ex = ((i * 137f + ui.gameTime * 35f) % size.width)
                            val ey = (size.height - ((i * 93f + ui.gameTime * 50f) % size.height))
                            drawCircle(Color(0xAAFF9F1C), 3.dp.toPx(), Offset(ex, ey))
                        }
                    } else if (mapDef.weatherKind == "wind") {
                        for (i in 0..4) {
                            val wy = size.height * (0.12f + i * 0.18f)
                            val wx = size.width - ((ui.gameTime * 220f + i * 170f) % (size.width + 120f))
                            drawLine(Color(0x55FFFFFF), Offset(wx, wy), Offset(wx + 52f, wy), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                        }
                    }

                    // Yard Defense Laser Turrets
                    ui.turrets.forEach { turret ->
                        drawYardTurret(
                            center = Offset(gridLeft - cellW * 0.36f, turret.row * cellH + cellH * 0.56f),
                            unit = unit * 0.9f,
                            ready = turret.ready,
                            level = ui.yardTurretLevel,
                        )
                    }

                    // Plants
                    ui.plants.forEach { p ->
                        val center = Offset(gridLeft + (p.col + 0.5f) * cellW, p.row * cellH + cellH * 0.55f)
                        drawPlantSprite(
                            plantId = p.plantId,
                            center = center,
                            unit = unit,
                            tier = p.visualTier,
                            animPhase = p.animPhase,
                            attackRecoil = p.attackRecoil,
                            chargeGlow = p.chargeGlow,
                            hitFlash = p.hitFlash,
                        )
                        if (p.hp < p.maxHp) {
                            val ratio = (p.hp / p.maxHp).coerceIn(0f, 1f)
                            drawRoundRect(
                                Color(0x88000000),
                                Offset(center.x - unit * 0.32f, center.y - unit * 0.44f),
                                Size(unit * 0.64f, 5.dp.toPx()),
                                CornerRadius(4f),
                            )
                            drawRoundRect(
                                if (ratio > 0.4f) MeadowGreen else DangerRed,
                                Offset(center.x - unit * 0.32f, center.y - unit * 0.44f),
                                Size(unit * 0.64f * ratio, 5.dp.toPx()),
                                CornerRadius(4f),
                            )
                        }
                    }

                    // Zombies sorted by lane depth (ground first, then flying on top!)
                    ui.zombies.sortedWith(compareBy({ it.row }, { it.isFlying })).forEach { z ->
                        val gCenter = Offset(gridLeft + z.x * cellW, z.row * cellH + cellH * 0.58f)
                        drawZombieSprite(
                            zombieId = z.zombieId,
                            groundCenter = gCenter,
                            unit = unit,
                            level = z.level,
                            animPhase = z.animPhase,
                            hitFlash = z.hitFlash,
                            slowed = z.slowTimer > 0f,
                            frozen = z.freezeTimer > 0f,
                            attacking = z.attacking,
                        )
                        if (z.hp < z.maxHp || z.isBoss) {
                            val ratio = (z.hp / z.maxHp).coerceIn(0f, 1f)
                            val barY = gCenter.y - (if (z.isFlying) unit * 1.15f else unit * 0.52f)
                            drawRoundRect(
                                Color(0xAA000000),
                                Offset(gCenter.x - unit * 0.32f, barY),
                                Size(unit * 0.64f, 5.dp.toPx()),
                                CornerRadius(4f),
                            )
                            drawRoundRect(
                                if (z.isBoss) Color(0xFFFFB703) else DangerRed,
                                Offset(gCenter.x - unit * 0.32f, barY),
                                Size(unit * 0.64f * ratio, 5.dp.toPx()),
                                CornerRadius(4f),
                            )
                        }
                    }

                    // Projectiles
                    ui.projectiles.forEach { pr ->
                        val px = gridLeft + pr.x * cellW
                        val py = pr.row * cellH + cellH * 0.45f + pr.yOffset * cellH * 0.5f
                        drawCircle(pr.color.copy(alpha = 0.45f), unit * 0.19f, Offset(px, py))
                        drawCircle(pr.color, unit * 0.11f, Offset(px, py))
                        drawCircle(Color.White, unit * 0.055f, Offset(px, py))
                    }

                    // Piercing Laser Beams! (bright white core + glowing outer aura)
                    ui.lasers.forEach { beam ->
                        val alpha = (beam.life / beam.maxLife).coerceIn(0f, 1f)
                        val startX = gridLeft + beam.startCol * cellW
                        val endX = gridLeft + beam.endX * cellW
                        val y = beam.row * cellH + cellH * 0.42f
                        drawLine(
                            color = beam.color.copy(alpha = alpha * 0.45f),
                            start = Offset(startX, y),
                            end = Offset(endX, y),
                            strokeWidth = unit * (if (beam.isTurret) 0.55f else 0.34f),
                            cap = StrokeCap.Round,
                        )
                        drawLine(
                            color = beam.color.copy(alpha = alpha * 0.9f),
                            start = Offset(startX, y),
                            end = Offset(endX, y),
                            strokeWidth = unit * (if (beam.isTurret) 0.28f else 0.16f),
                            cap = StrokeCap.Round,
                        )
                        drawLine(
                            color = Color.White.copy(alpha = alpha),
                            start = Offset(startX, y),
                            end = Offset(endX, y),
                            strokeWidth = unit * (if (beam.isTurret) 0.11f else 0.065f),
                            cap = StrokeCap.Round,
                        )
                    }

                    // Explosion & impact particles
                    ui.particles.forEach { pt ->
                        val a = (pt.life / pt.maxLife).coerceIn(0f, 1f)
                        drawCircle(
                            color = pt.color.copy(alpha = a),
                            radius = unit * pt.radius * (0.5f + a * 0.7f),
                            center = Offset(gridLeft + pt.x * cellW, pt.y * cellH),
                        )
                    }

                    // Collectible Sun Orbs
                    ui.sunOrbs.forEach { orb ->
                        drawSunOrb(
                            center = Offset(gridLeft + orb.x * cellW, orb.y * cellH),
                            radius = unit * 0.27f,
                            time = ui.gameTime + orb.uid,
                        )
                    }
                }

                // Epic Level-Entry Countdown Banner!
                val introText = when (ui.phase) {
                    BattlePhase.INTRO_SWEEP -> "ĐANG QUÉT ĐỘI QUÂN..."
                    BattlePhase.COUNTDOWN_READY -> "SẴN SÀNG!"
                    BattlePhase.COUNTDOWN_SET -> "ĐẶT CÂY!"
                    BattlePhase.COUNTDOWN_CLASH -> "CHIẾN ĐẤU!"
                    else -> null
                }
                androidx.compose.animation.AnimatedVisibility(
                    visible = introText != null,
                    enter = scaleIn(),
                    exit = scaleOut(),
                    modifier = Modifier.align(Alignment.Center),
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = if (ui.phase == BattlePhase.COUNTDOWN_CLASH) DangerRed else SunGold,
                        border = BorderStroke(3.dp, InkOutline),
                        shadowElevation = 10.dp,
                        modifier = Modifier.clickable { sim.skipIntro() },
                    ) {
                        Text(
                            text = introText.orEmpty(),
                            style = MaterialTheme.typography.displayMedium,
                            color = if (ui.phase == BattlePhase.COUNTDOWN_CLASH) Color.White else InkOutline,
                            modifier = Modifier.padding(horizontal = 28.dp, vertical = 12.dp),
                        )
                    }
                }

                // Huge Wave Alert Banner
                androidx.compose.animation.AnimatedVisibility(
                    visible = ui.hugeWaveBannerTimer > 0f && ui.phase == BattlePhase.PLAYING,
                    enter = scaleIn(),
                    exit = scaleOut(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = DangerRed,
                        border = BorderStroke(2.5.dp, SunGold),
                    ) {
                        Text(
                            text = "CẢNH BÁO: ĐỢT TẤN CÔNG LỚN!",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }

        // Victory / Defeat Result Dialog
        if (ui.phase == BattlePhase.VICTORY || ui.phase == BattlePhase.DEFEAT) {
            val won = ui.phase == BattlePhase.VICTORY
            AlertDialog(
                onDismissRequest = onExit,
                containerColor = Color(0xFFFFF8EB),
                title = {
                    Text(
                        text = if (won) "CHIẾN THẮNG RỰC RỠ!" else "THẤT BẠI — THỬ LẠI NHÉ!",
                        style = MaterialTheme.typography.headlineMedium,
                        color = if (won) MeadowGreen else DangerRed,
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Tổng quái hạ gục: ${ui.defeatedTotal}", style = MaterialTheme.typography.bodyLarge, color = InkOutline)
                        Text("Zombie bay đã bắn hạ: ${ui.defeatedFlying}", style = MaterialTheme.typography.bodyLarge, color = InkOutline)
                        Text("Hạ gục bằng tia Laser: ${ui.laserKills}", style = MaterialTheme.typography.bodyLarge, color = InkOutline)
                        Text(
                            "Phần thưởng: +${ui.rewardCoins} Vàng  •  +${ui.rewardGems} Đá Quý",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color(0xFFC97B00),
                        )
                    }
                },
                confirmButton = {
                    ComicButton(
                        text = "VỀ MENU CHÍNH",
                        tag = "battle_finish_button",
                        onClick = onExit,
                    )
                },
            )
        }
    }
}
