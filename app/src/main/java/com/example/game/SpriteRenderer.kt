package com.example.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.model.GameCatalog
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private val Ink = Color(0xFF231A12)

fun DrawScope.drawPlantSprite(
    plantId: String,
    center: Offset,
    unit: Float,
    tier: Int,
    animPhase: Float,
    attackRecoil: Float = 0f,
    chargeGlow: Float = 0f,
    hitFlash: Float = 0f,
) {
    val def = GameCatalog.plantById(plantId)
    val bob = sin(animPhase) * unit * 0.045f
    val recoilX = -attackRecoil * unit * 0.11f
    val cx = center.x + recoilX
    val cy = center.y + bob
    val strokeW = (unit * 0.048f).coerceAtLeast(1.8f)

    // Soft cartoon ground shadow
    drawOval(
        color = Color(0x45000000),
        topLeft = Offset(center.x - unit * 0.34f, center.y + unit * 0.27f),
        size = Size(unit * 0.68f, unit * 0.18f),
    )

    // Evolution aura for tier 3+
    if (tier >= 3) {
        val auraColor = when (tier) {
            5 -> Color(0xFFFFD166)
            4 -> def.accentColor
            else -> Color(0xFF90E0EF)
        }
        val pulse = 0.42f + abs(sin(animPhase * 1.4f)) * 0.12f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(auraColor.copy(alpha = 0.50f), Color.Transparent),
                center = Offset(cx, cy),
                radius = unit * pulse * 1.45f,
            ),
            radius = unit * pulse * 1.45f,
            center = Offset(cx, cy),
        )
    }

    // Stem & comic leaves
    val stemPath = Path().apply {
        moveTo(cx - unit * 0.05f, center.y + unit * 0.32f)
        quadraticTo(cx - unit * 0.10f, cy + unit * 0.10f, cx, cy - unit * 0.02f)
        quadraticTo(cx + unit * 0.10f, cy + unit * 0.12f, cx + unit * 0.06f, center.y + unit * 0.32f)
        close()
    }
    drawPath(stemPath, color = if (hitFlash > 0f) Color.White else Color(0xFF2D9348))
    drawPath(stemPath, color = Ink, style = Stroke(strokeW * 0.7f))

    // Left & right leaves
    drawOval(
        color = if (hitFlash > 0f) Color.White else Color(0xFF52B788),
        topLeft = Offset(cx - unit * 0.34f, center.y + unit * 0.18f),
        size = Size(unit * 0.30f, unit * 0.15f),
    )
    drawOval(
        color = Ink,
        topLeft = Offset(cx - unit * 0.34f, center.y + unit * 0.18f),
        size = Size(unit * 0.30f, unit * 0.15f),
        style = Stroke(strokeW * 0.65f),
    )
    drawOval(
        color = if (hitFlash > 0f) Color.White else Color(0xFF52B788),
        topLeft = Offset(cx + unit * 0.05f, center.y + unit * 0.18f),
        size = Size(unit * 0.30f, unit * 0.15f),
    )
    drawOval(
        color = Ink,
        topLeft = Offset(cx + unit * 0.05f, center.y + unit * 0.18f),
        size = Size(unit * 0.30f, unit * 0.15f),
        style = Stroke(strokeW * 0.65f),
    )

    val mainBody = if (hitFlash > 0f) Color.White else def.accentColor
    when (plantId) {
        "sun_dynamo" -> {
            // Rotating petal ring
            val petalCount = if (tier >= 4) 12 else 10
            for (i in 0 until petalCount) {
                val ang = animPhase * 0.35f + i * (2 * PI.toFloat() / petalCount)
                val px = cx + cos(ang) * unit * 0.25f
                val py = cy - unit * 0.08f + sin(ang) * unit * 0.25f
                drawCircle(
                    color = if (tier >= 5 && i % 2 == 0) Color(0xFFFFF3B0) else Color(0xFFFFB703),
                    radius = unit * 0.13f,
                    center = Offset(px, py),
                )
                drawCircle(
                    color = Ink,
                    radius = unit * 0.13f,
                    center = Offset(px, py),
                    style = Stroke(strokeW * 0.55f),
                )
            }
            drawCircle(
                color = if (hitFlash > 0f) Color.White else Color(0xFFFF9F1C),
                radius = unit * 0.24f,
                center = Offset(cx, cy - unit * 0.08f),
            )
            drawCircle(Ink, unit * 0.24f, Offset(cx, cy - unit * 0.08f), style = Stroke(strokeW))
            if (chargeGlow > 0.15f) {
                drawCircle(
                    Color(0xFFFFF8C4).copy(alpha = chargeGlow * 0.7f),
                    unit * (0.28f + chargeGlow * 0.12f),
                    Offset(cx, cy - unit * 0.08f),
                )
            }
            drawCartoonFace(Offset(cx, cy - unit * 0.08f), unit * 0.16f, happy = true)
        }

        "prism_laser", "chrono_fern" -> {
            // Faceted crystal head firing laser rays!
            val crystal = Path().apply {
                moveTo(cx, cy - unit * 0.42f)
                lineTo(cx + unit * 0.28f, cy - unit * 0.18f)
                lineTo(cx + unit * 0.24f, cy + unit * 0.08f)
                lineTo(cx, cy + unit * 0.18f)
                lineTo(cx - unit * 0.24f, cy + unit * 0.08f)
                lineTo(cx - unit * 0.28f, cy - unit * 0.18f)
                close()
            }
            drawPath(crystal, color = mainBody)
            drawPath(crystal, color = Ink, style = Stroke(strokeW))
            // Inner crystal shine
            drawCircle(
                color = Color.White.copy(alpha = 0.65f + chargeGlow * 0.35f),
                radius = unit * (0.11f + chargeGlow * 0.07f),
                center = Offset(cx + unit * 0.12f, cy - unit * 0.08f),
            )
            // Laser emitter snout
            drawRoundRect(
                color = if (tier >= 4) Color(0xFFFFD166) else Color(0xFF1D3557),
                topLeft = Offset(cx + unit * 0.14f, cy - unit * 0.18f),
                size = Size(unit * 0.28f, unit * 0.20f),
                cornerRadius = CornerRadius(unit * 0.06f),
            )
            drawRoundRect(
                color = Ink,
                topLeft = Offset(cx + unit * 0.14f, cy - unit * 0.18f),
                size = Size(unit * 0.28f, unit * 0.20f),
                cornerRadius = CornerRadius(unit * 0.06f),
                style = Stroke(strokeW * 0.7f),
            )
            drawCartoonFace(Offset(cx - unit * 0.03f, cy - unit * 0.09f), unit * 0.14f, fierce = true)
        }

        "sky_flak" -> {
            // Cute leaf turret angled skyward to hunt flying zombies!
            drawCircle(color = Color(0xFF38B000), radius = unit * 0.25f, center = Offset(cx, cy + unit * 0.02f))
            drawCircle(Ink, unit * 0.25f, Offset(cx, cy + unit * 0.02f), style = Stroke(strokeW))
            rotate(degrees = -38f, pivot = Offset(cx, cy - unit * 0.02f)) {
                drawRoundRect(
                    color = if (tier >= 4) Color(0xFFFFB703) else Color(0xFFFB8500),
                    topLeft = Offset(cx - unit * 0.05f, cy - unit * 0.14f),
                    size = Size(unit * 0.44f, unit * 0.22f),
                    cornerRadius = CornerRadius(unit * 0.08f),
                )
                drawRoundRect(
                    color = Ink,
                    topLeft = Offset(cx - unit * 0.05f, cy - unit * 0.14f),
                    size = Size(unit * 0.44f, unit * 0.22f),
                    cornerRadius = CornerRadius(unit * 0.08f),
                    style = Stroke(strokeW * 0.75f),
                )
                if (tier >= 3) {
                    drawCircle(Color(0xFF4CC9F0), unit * 0.08f, Offset(cx + unit * 0.36f, cy - unit * 0.03f))
                }
            }
            drawCartoonFace(Offset(cx - unit * 0.04f, cy), unit * 0.14f, fierce = true)
        }

        "shield_root" -> {
            // Chunky armored nut/root shield with comic thorns!
            drawRoundRect(
                color = if (hitFlash > 0f) Color.White else Color(0xFF8D6E63),
                topLeft = Offset(cx - unit * 0.31f, cy - unit * 0.32f),
                size = Size(unit * 0.62f, unit * 0.60f),
                cornerRadius = CornerRadius(unit * 0.22f),
            )
            drawRoundRect(
                color = Ink,
                topLeft = Offset(cx - unit * 0.31f, cy - unit * 0.32f),
                size = Size(unit * 0.62f, unit * 0.60f),
                cornerRadius = CornerRadius(unit * 0.22f),
                style = Stroke(strokeW * 1.1f),
            )
            // Metal plate band at tier 2+
            if (tier >= 2) {
                drawRoundRect(
                    color = if (tier >= 5) Color(0xFFFFD166) else Color(0xFF90A4AE),
                    topLeft = Offset(cx - unit * 0.28f, cy + unit * 0.06f),
                    size = Size(unit * 0.56f, unit * 0.14f),
                    cornerRadius = CornerRadius(unit * 0.06f),
                )
                drawRoundRect(
                    color = Ink,
                    topLeft = Offset(cx - unit * 0.28f, cy + unit * 0.06f),
                    size = Size(unit * 0.56f, unit * 0.14f),
                    cornerRadius = CornerRadius(unit * 0.06f),
                    style = Stroke(strokeW * 0.6f),
                )
            }
            // Side thorns
            val spikeColor = if (tier >= 4) Color(0xFFFFB703) else Color(0xFFDCE775)
            listOf(-1f, 1f).forEach { dir ->
                val p = Path().apply {
                    moveTo(cx + dir * unit * 0.29f, cy - unit * 0.16f)
                    lineTo(cx + dir * unit * 0.43f, cy - unit * 0.06f)
                    lineTo(cx + dir * unit * 0.29f, cy + unit * 0.04f)
                    close()
                }
                drawPath(p, spikeColor)
                drawPath(p, Ink, style = Stroke(strokeW * 0.6f))
            }
            drawCartoonFace(Offset(cx, cy - unit * 0.10f), unit * 0.16f, happy = false)
        }

        "plasma_mortar" -> {
            // Heavy cartoon mortar head glowing pink-violet
            drawCircle(color = if (hitFlash > 0f) Color.White else Color(0xFF7209B7), radius = unit * 0.29f, center = Offset(cx, cy - unit * 0.04f))
            drawCircle(Ink, unit * 0.29f, Offset(cx, cy - unit * 0.04f), style = Stroke(strokeW))
            drawCircle(color = Color(0xFFFF4D8D), radius = unit * 0.16f, center = Offset(cx + unit * 0.06f, cy - unit * 0.24f))
            drawCircle(Ink, unit * 0.16f, Offset(cx + unit * 0.06f, cy - unit * 0.24f), style = Stroke(strokeW * 0.7f))
            drawCircle(Color.White, unit * 0.07f, Offset(cx + unit * 0.06f, cy - unit * 0.24f))
            drawCartoonFace(Offset(cx, cy - unit * 0.02f), unit * 0.15f, fierce = true)
        }

        else -> {
            // Volt Repeater / Frost Capacitor
            drawCircle(color = mainBody, radius = unit * 0.26f, center = Offset(cx, cy - unit * 0.06f))
            drawCircle(Ink, unit * 0.26f, Offset(cx, cy - unit * 0.06f), style = Stroke(strokeW))
            drawRoundRect(
                color = if (tier >= 4) Color(0xFFFFD166) else def.secondaryColor,
                topLeft = Offset(cx + unit * 0.12f, cy - unit * 0.16f),
                size = Size(unit * 0.28f, unit * 0.18f),
                cornerRadius = CornerRadius(unit * 0.07f),
            )
            drawRoundRect(
                color = Ink,
                topLeft = Offset(cx + unit * 0.12f, cy - unit * 0.16f),
                size = Size(unit * 0.28f, unit * 0.18f),
                cornerRadius = CornerRadius(unit * 0.07f),
                style = Stroke(strokeW * 0.7f),
            )
            if (tier >= 3 && plantId == "volt_repeater") {
                // Double barrel evo visual!
                drawRoundRect(
                    color = Color(0xFF00D4FF),
                    topLeft = Offset(cx + unit * 0.14f, cy - unit * 0.26f),
                    size = Size(unit * 0.24f, unit * 0.10f),
                    cornerRadius = CornerRadius(unit * 0.04f),
                )
            }
            drawCartoonFace(Offset(cx - unit * 0.03f, cy - unit * 0.06f), unit * 0.15f, fierce = true)
        }
    }

    // Evolution accessories across ALL plants (clear visual upgrade reward!)
    if (tier >= 2) {
        // Aviator goggles / tech visor
        drawRoundRect(
            color = Color(0xFF00D4FF).copy(alpha = 0.85f),
            topLeft = Offset(cx - unit * 0.18f, cy - unit * 0.24f),
            size = Size(unit * 0.30f, unit * 0.08f),
            cornerRadius = CornerRadius(unit * 0.04f),
        )
        drawRoundRect(
            color = Ink,
            topLeft = Offset(cx - unit * 0.18f, cy - unit * 0.24f),
            size = Size(unit * 0.30f, unit * 0.08f),
            cornerRadius = CornerRadius(unit * 0.04f),
            style = Stroke(strokeW * 0.5f),
        )
    }
    if (tier >= 5) {
        // Golden Legend Crown!
        val crown = Path().apply {
            moveTo(cx - unit * 0.16f, cy - unit * 0.33f)
            lineTo(cx - unit * 0.20f, cy - unit * 0.49f)
            lineTo(cx - unit * 0.07f, cy - unit * 0.40f)
            lineTo(cx, cy - unit * 0.53f)
            lineTo(cx + unit * 0.07f, cy - unit * 0.40f)
            lineTo(cx + unit * 0.20f, cy - unit * 0.49f)
            lineTo(cx + unit * 0.16f, cy - unit * 0.33f)
            close()
        }
        drawPath(crown, Color(0xFFFFD166))
        drawPath(crown, Ink, style = Stroke(strokeW * 0.6f))
    }
}

fun DrawScope.drawZombieSprite(
    zombieId: String,
    groundCenter: Offset,
    unit: Float,
    level: Int,
    animPhase: Float,
    hitFlash: Float = 0f,
    slowed: Boolean = false,
    frozen: Boolean = false,
    attacking: Boolean = false,
) {
    val def = GameCatalog.zombieById(zombieId)
    val isFly = def.isFlying
    val scale = if (def.isBoss) 1.38f else 1f
    val u = unit * scale
    val strokeW = (u * 0.046f).coerceAtLeast(1.7f)

    val hoverY = if (isFly) -unit * 0.52f + sin(animPhase * 0.9f) * unit * 0.09f else -abs(sin(animPhase)) * u * 0.06f
    val cx = groundCenter.x
    val cy = groundCenter.y + hoverY

    // Ground shadow stays ON THE GROUND even when zombie is flying so players gauge lane clearly!
    drawOval(
        color = Color(if (isFly) 0x38000000 else 0x52000000),
        topLeft = Offset(groundCenter.x - u * 0.30f, groundCenter.y + unit * 0.25f),
        size = Size(u * 0.60f, unit * 0.16f),
    )

    val bodyTint = when {
        hitFlash > 0f -> Color.White
        frozen -> Color(0xFFE0AAFF)
        slowed -> Color(0xFF90E0EF)
        else -> def.bodyColor
    }

    // Special airborne gear behind body
    if (zombieId == "balloon_raider") {
        // Big bouncy cartoon balloon!
        drawLine(
            color = Ink,
            start = Offset(cx, cy - u * 0.18f),
            end = Offset(cx, cy - u * 0.45f),
            strokeWidth = strokeW * 0.7f,
        )
        drawOval(
            color = if (level >= 4) Color(0xFFFFB703) else Color(0xFFFF4D8D),
            topLeft = Offset(cx - u * 0.26f, cy - u * 0.85f),
            size = Size(u * 0.52f, u * 0.44f),
        )
        drawOval(
            color = Ink,
            topLeft = Offset(cx - u * 0.26f, cy - u * 0.85f),
            size = Size(u * 0.52f, u * 0.44f),
            style = Stroke(strokeW),
        )
        drawCircle(Color.White.copy(alpha = 0.55f), u * 0.07f, Offset(cx - u * 0.10f, cy - u * 0.71f))
    } else if (zombieId == "jetpack_baron") {
        // Rocket backpack + roaring flame!
        val flameLen = u * (0.20f + abs(sin(animPhase * 2.2f)) * 0.18f)
        drawRoundRect(
            color = Color(0xFF546E7A),
            topLeft = Offset(cx + u * 0.10f, cy - u * 0.10f),
            size = Size(u * 0.22f, u * 0.32f),
            cornerRadius = CornerRadius(u * 0.06f),
        )
        drawRoundRect(Ink, Offset(cx + u * 0.10f, cy - u * 0.10f), Size(u * 0.22f, u * 0.32f), CornerRadius(u * 0.06f), style = Stroke(strokeW * 0.7f))
        val flame = Path().apply {
            moveTo(cx + u * 0.12f, cy + u * 0.22f)
            lineTo(cx + u * 0.21f, cy + u * 0.22f + flameLen)
            lineTo(cx + u * 0.30f, cy + u * 0.22f)
            close()
        }
        drawPath(flame, Color(0xFFFFB703))
    } else if (zombieId == "storm_glider") {
        // Flapping neon glider wings
        val wingLift = sin(animPhase * 1.4f) * u * 0.12f
        val leftWing = Path().apply {
            moveTo(cx, cy - u * 0.10f)
            lineTo(cx + u * 0.44f, cy - u * 0.38f + wingLift)
            lineTo(cx + u * 0.34f, cy + u * 0.04f)
            close()
        }
        drawPath(leftWing, Color(0xFF00D4FF))
        drawPath(leftWing, Ink, style = Stroke(strokeW * 0.7f))
    } else if (zombieId == "airship_boss") {
        // Huge comic blimp hull!
        drawOval(
            color = if (hitFlash > 0f) Color.White else Color(0xFFE63946),
            topLeft = Offset(cx - u * 0.50f, cy - u * 0.62f),
            size = Size(u * 1.0f, u * 0.52f),
        )
        drawOval(Ink, Offset(cx - u * 0.50f, cy - u * 0.62f), Size(u * 1.0f, u * 0.52f), style = Stroke(strokeW * 1.15f))
        drawRect(Color(0xFFFFB703), Offset(cx - u * 0.42f, cy - u * 0.40f), Size(u * 0.84f, u * 0.08f))
    }

    // Animated legs (for ground zombies)
    if (!isFly) {
        val step = sin(animPhase) * u * 0.10f
        drawLine(Ink, Offset(cx - u * 0.10f, cy + u * 0.14f), Offset(cx - u * 0.12f + step, groundCenter.y + u * 0.28f), strokeWidth = strokeW * 1.7f, cap = StrokeCap.Round)
        drawLine(Ink, Offset(cx + u * 0.10f, cy + u * 0.14f), Offset(cx + u * 0.12f - step, groundCenter.y + u * 0.28f), strokeWidth = strokeW * 1.7f, cap = StrokeCap.Round)
    }

    // Coat / Torso
    drawRoundRect(
        color = if (hitFlash > 0f) Color.White else def.accentColor,
        topLeft = Offset(cx - u * 0.20f, cy - u * 0.02f),
        size = Size(u * 0.40f, u * 0.28f),
        cornerRadius = CornerRadius(u * 0.09f),
    )
    drawRoundRect(Ink, Offset(cx - u * 0.20f, cy - u * 0.02f), Size(u * 0.40f, u * 0.28f), CornerRadius(u * 0.09f), style = Stroke(strokeW * 0.8f))

    // Reaching cartoon arm
    val chomp = if (attacking) sin(animPhase * 2.5f) * u * 0.07f else 0f
    drawLine(
        color = bodyTint,
        start = Offset(cx - u * 0.14f, cy + u * 0.06f),
        end = Offset(cx - u * 0.38f, cy + u * 0.04f + chomp),
        strokeWidth = strokeW * 2.1f,
        cap = StrokeCap.Round,
    )

    // Goofy Zombie Head
    drawCircle(color = bodyTint, radius = u * 0.23f, center = Offset(cx, cy - u * 0.16f))
    drawCircle(Ink, u * 0.23f, Offset(cx, cy - u * 0.16f), style = Stroke(strokeW))

    // Cone / Iron Shield / Upgrade Crown
    if (zombieId == "cone_scout") {
        val cone = Path().apply {
            moveTo(cx - u * 0.18f, cy - u * 0.30f)
            lineTo(cx, cy - u * 0.62f)
            lineTo(cx + u * 0.18f, cy - u * 0.30f)
            close()
        }
        drawPath(cone, if (level >= 4) Color(0xFFFFD166) else Color(0xFFFF7043))
        drawPath(cone, Ink, style = Stroke(strokeW * 0.8f))
    }
    if (zombieId == "shield_brute") {
        drawRoundRect(
            color = if (level >= 4) Color(0xFF90CAF9) else Color(0xFF546E7A),
            topLeft = Offset(cx - u * 0.42f, cy - u * 0.18f),
            size = Size(u * 0.20f, u * 0.46f),
            cornerRadius = CornerRadius(u * 0.05f),
        )
        drawRoundRect(Ink, Offset(cx - u * 0.42f, cy - u * 0.18f), Size(u * 0.20f, u * 0.46f), CornerRadius(u * 0.05f), style = Stroke(strokeW * 0.9f))
    }

    // Wide goofy comic eyes looking LEFT
    drawCircle(Color.White, u * 0.08f, Offset(cx - u * 0.10f, cy - u * 0.19f))
    drawCircle(Ink, u * 0.08f, Offset(cx - u * 0.10f, cy - u * 0.19f), style = Stroke(strokeW * 0.55f))
    drawCircle(Ink, u * 0.035f, Offset(cx - u * 0.12f, cy - u * 0.19f))
    drawCircle(Color.White, u * 0.06f, Offset(cx + u * 0.05f, cy - u * 0.18f))
    drawCircle(Ink, u * 0.06f, Offset(cx + u * 0.05f, cy - u * 0.18f), style = Stroke(strokeW * 0.55f))
    drawCircle(Ink, u * 0.025f, Offset(cx + u * 0.03f, cy - u * 0.18f))

    // Upgrade badge ring for high level zombies (Lab / Shop preview!)
    if (level >= 3) {
        drawCircle(
            color = Color(0xFFFFB703),
            radius = u * 0.07f,
            center = Offset(cx + u * 0.18f, cy - u * 0.34f),
        )
    }
}

private fun DrawScope.drawCartoonFace(
    center: Offset,
    radius: Float,
    happy: Boolean = false,
    fierce: Boolean = false,
) {
    val eyeY = center.y - radius * 0.15f
    // Eyes
    drawCircle(Ink, radius * 0.24f, Offset(center.x - radius * 0.38f, eyeY))
    drawCircle(Color.White, radius * 0.09f, Offset(center.x - radius * 0.42f, eyeY - radius * 0.08f))
    drawCircle(Ink, radius * 0.24f, Offset(center.x + radius * 0.34f, eyeY))
    drawCircle(Color.White, radius * 0.09f, Offset(center.x + radius * 0.30f, eyeY - radius * 0.08f))

    if (fierce) {
        drawLine(Ink, Offset(center.x - radius * 0.65f, eyeY - radius * 0.42f), Offset(center.x - radius * 0.14f, eyeY - radius * 0.22f), strokeWidth = radius * 0.14f, cap = StrokeCap.Round)
        drawLine(Ink, Offset(center.x + radius * 0.12f, eyeY - radius * 0.22f), Offset(center.x + radius * 0.60f, eyeY - radius * 0.42f), strokeWidth = radius * 0.14f, cap = StrokeCap.Round)
    }

    if (happy) {
        drawArc(
            color = Ink,
            startAngle = 15f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(center.x - radius * 0.35f, center.y + radius * 0.05f),
            size = Size(radius * 0.70f, radius * 0.42f),
            style = Stroke(width = radius * 0.14f, cap = StrokeCap.Round),
        )
    }
}

fun DrawScope.drawSunOrb(center: Offset, radius: Float, time: Float) {
    val glow = 1.35f + sin(time * 5f) * 0.12f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFD166).copy(alpha = 0.7f), Color.Transparent),
            center = center,
            radius = radius * glow,
        ),
        radius = radius * glow,
        center = center,
    )
    drawCircle(Color(0xFFFFB703), radius, center)
    drawCircle(Color(0xFFFFF3B0), radius * 0.66f, center)
    drawCircle(Ink, radius, center, style = Stroke((radius * 0.12f).coerceAtLeast(1.5f)))
}

fun DrawScope.drawYardTurret(center: Offset, unit: Float, ready: Boolean, level: Int) {
    val w = unit * 0.56f
    val h = unit * 0.42f
    drawRoundRect(
        color = if (ready) (if (level >= 4) Color(0xFFFFB703) else Color(0xFF00B4D8)) else Color(0xFF78909C),
        topLeft = Offset(center.x - w / 2, center.y - h / 2),
        size = Size(w, h),
        cornerRadius = CornerRadius(unit * 0.10f),
    )
    drawRoundRect(
        color = Ink,
        topLeft = Offset(center.x - w / 2, center.y - h / 2),
        size = Size(w, h),
        cornerRadius = CornerRadius(unit * 0.10f),
        style = Stroke((unit * 0.045f).coerceAtLeast(1.6f)),
    )
    if (ready) {
        drawCircle(Color.White, unit * 0.11f, Offset(center.x + w * 0.18f, center.y))
        drawCircle(Color(0xFF00F5D4), unit * 0.06f, Offset(center.x + w * 0.18f, center.y))
    }
}
