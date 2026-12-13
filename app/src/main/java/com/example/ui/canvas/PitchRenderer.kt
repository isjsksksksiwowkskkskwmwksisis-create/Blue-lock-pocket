package com.example.ui.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.game.engine.PitchConfig
import com.example.game.model.*
import com.example.ui.theme.*
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private const val CAM_VIEW_W = 940f
private const val CAM_VIEW_H = 528f

@Composable
fun PitchCanvas(
    state: MatchState,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = TurfApronGreen)

        val scale = minOf(size.width / CAM_VIEW_W, size.height / CAM_VIEW_H)
        val viewWorldW = size.width / scale
        val viewWorldH = size.height / scale

        // Follow camera weighted toward controlled striker + ball
        val ctrl = state.players.firstOrNull { it.isControlled }
        val focusX = if (ctrl != null) ctrl.x * 0.72f + state.ball.x * 0.28f else state.ball.x
        val focusY = if (ctrl != null) ctrl.y * 0.72f + state.ball.y * 0.28f else state.ball.y

        val minCamX = -60f
        val maxCamX = (PitchConfig.WIDTH - viewWorldW + 60f).coerceAtLeast(minCamX)
        val minCamY = -44f
        val maxCamY = (PitchConfig.HEIGHT - viewWorldH + 44f).coerceAtLeast(minCamY)

        val camX = (focusX - viewWorldW / 2f).coerceIn(minCamX, maxCamX)
        val camY = (focusY - viewWorldH / 2f).coerceIn(minCamY, maxCamY)

        val shakeX = if (state.screenShake > 0.2f) (Random.nextFloat() - 0.5f) * state.screenShake * 1.6f else 0f
        val shakeY = if (state.screenShake > 0.2f) (Random.nextFloat() - 0.5f) * state.screenShake * 1.6f else 0f

        withTransform({
            scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
            translate(left = -camX + shakeX, top = -camY + shakeY)
        }) {
            drawCyberPitch(state)
            drawParticles(state.particles)
            drawEntitiesDepthSorted(state)
            drawShotChargeBar(state)
        }

        // Off-screen ball indicator arrow if ball is outside current camera view
        drawOffscreenBallIndicator(
            ball = state.ball,
            camX = camX,
            camY = camY,
            viewWorldW = viewWorldW,
            viewWorldH = viewWorldH,
            scale = scale
        )
    }
}

@Composable
fun PitchRadarMinimap(
    state: MatchState,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        // Green grass pitch radar background
        drawRect(color = TurfDark.copy(alpha = 0.9f))
        drawRect(
            color = EgoCyan.copy(alpha = 0.7f),
            topLeft = Offset.Zero,
            size = size,
            style = Stroke(width = 2f)
        )
        // Center line & circle
        drawLine(
            color = PitchChalk.copy(alpha = 0.55f),
            start = Offset(size.width / 2f, 0f),
            end = Offset(size.width / 2f, size.height),
            strokeWidth = 1.5f
        )
        drawCircle(
            color = PitchChalk.copy(alpha = 0.55f),
            radius = size.height * 0.16f,
            center = Offset(size.width / 2f, size.height / 2f),
            style = Stroke(width = 1.5f)
        )

        val sx = size.width / PitchConfig.WIDTH
        val sy = size.height / PitchConfig.HEIGHT

        // Players
        for (p in state.players) {
            val dotColor = when {
                p.isControlled -> DirectLime
                p.team == TeamSide.BLUE_LOCK -> EgoCyan
                else -> RivalCrimson
            }
            val dotSize = if (p.isControlled) 5.5f else 4f
            drawRect(
                color = dotColor,
                topLeft = Offset(p.x * sx - dotSize / 2f, p.y * sy - dotSize / 2f),
                size = Size(dotSize, dotSize)
            )
        }

        // Ball
        drawRect(
            color = FlowGold,
            topLeft = Offset(state.ball.x * sx - 3f, state.ball.y * sy - 3f),
            size = Size(6f, 6f)
        )
    }
}

private fun DrawScope.drawOffscreenBallIndicator(
    ball: BallEntity,
    camX: Float,
    camY: Float,
    viewWorldW: Float,
    viewWorldH: Float,
    scale: Float
) {
    val bx = (ball.x - camX) * scale
    val by = (ball.y - camY) * scale
    if (bx in 16f..(size.width - 16f) && by in 16f..(size.height - 16f)) return

    val cx = size.width / 2f
    val cy = size.height / 2f
    val angle = atan2(by - cy, bx - cx)
    val pad = 28f
    val ix = bx.coerceIn(pad, size.width - pad)
    val iy = by.coerceIn(pad + 44f, size.height - pad)

    val tip = Offset(ix + cos(angle) * 10f, iy + sin(angle) * 10f)
    drawCircle(color = PitchVoid.copy(alpha = 0.8f), radius = 14f, center = Offset(ix, iy))
    drawCircle(color = FlowGold, radius = 14f, center = Offset(ix, iy), style = Stroke(width = 2.5f))
    drawCircle(color = FlowGold, radius = 5f, center = tip)
}

private fun DrawScope.drawCyberPitch(state: MatchState) {
    val w = PitchConfig.WIDTH
    val h = PitchConfig.HEIGHT

    // Outer grass apron around touchlines
    drawRect(
        color = TurfApronGreen,
        topLeft = Offset(-70f, -50f),
        size = Size(w + 140f, h + 100f)
    )

    // Alternating mowed green grass stripes (16 vertical bands across 1600px)
    val stripes = 16
    val stripeW = w / stripes
    for (i in 0 until stripes) {
        drawRect(
            color = if (i % 2 == 0) TurfDark else TurfStripe,
            topLeft = Offset(i * stripeW, 0f),
            size = Size(stripeW + 0.5f, h)
        )
    }

    // Subtle 16-bit pixel grass blade tufts across the pitch
    val bladeHighlight = GrassBladeLight.copy(alpha = 0.55f)
    val bladeShadow = GrassBladeDark.copy(alpha = 0.45f)
    var gx = 36f
    var row = 0
    while (gx < w - 24f) {
        var gy = 28f + (row % 2) * 34f
        while (gy < h - 24f) {
            val hash = ((gx.toInt() * 73856093) xor (gy.toInt() * 19349663)) and 7
            val ox = (hash - 3) * 4f
            val color = if (hash % 2 == 0) bladeHighlight else bladeShadow
            drawRect(color = color, topLeft = Offset(gx + ox, gy), size = Size(4f, 2f))
            drawRect(color = color, topLeft = Offset(gx + ox + 2f, gy - 2f), size = Size(2f, 2f))
            gy += 68f
        }
        gx += 76f
        row++
    }

    // Flow screen tint if awakened
    if (state.isFlowActive) {
        drawRect(
            color = state.selectedStriker.auraColor.copy(alpha = 0.08f),
            topLeft = Offset.Zero,
            size = Size(w, h)
        )
    }

    val lineColor = PitchChalk.copy(alpha = 0.88f)
    val glowColor = EgoCyan.copy(alpha = 0.16f)

    // Outer pitch border (subtle neon rim + crisp white grass chalk)
    drawRect(color = glowColor, topLeft = Offset(-4f, -4f), size = Size(w + 8f, h + 8f), style = Stroke(width = 8f))
    drawRect(color = lineColor, topLeft = Offset.Zero, size = Size(w, h), style = Stroke(width = 3.5f))

    // Center line & circle
    drawLine(color = lineColor, start = Offset(w / 2f, 0f), end = Offset(w / 2f, h), strokeWidth = 3.5f)
    drawCircle(color = lineColor, radius = 115f, center = Offset(w / 2f, h / 2f), style = Stroke(width = 3.5f))
    drawRect(color = PitchChalk, topLeft = Offset(w / 2f - 5f, h / 2f - 5f), size = Size(10f, 10f))

    // Penalty boxes
    val boxW = 230f
    val boxH = 420f
    val boxTop = (h - boxH) / 2f
    drawRect(color = lineColor, topLeft = Offset(0f, boxTop), size = Size(boxW, boxH), style = Stroke(width = 3.5f))
    drawRect(color = lineColor, topLeft = Offset(w - boxW, boxTop), size = Size(boxW, boxH), style = Stroke(width = 3.5f))

    // 6-yard goal boxes
    val smallW = 90f
    val smallH = 260f
    val smallTop = (h - smallH) / 2f
    drawRect(color = lineColor, topLeft = Offset(0f, smallTop), size = Size(smallW, smallH), style = Stroke(width = 2.5f))
    drawRect(color = lineColor, topLeft = Offset(w - smallW, smallTop), size = Size(smallW, smallH), style = Stroke(width = 2.5f))

    // Left & Right Goal Cages with Pixel Net Mesh
    drawGoalCage(
        isLeft = true,
        ripple = state.netRippleLeft,
        accent = EgoCyan
    )
    drawGoalCage(
        isLeft = false,
        ripple = state.netRippleRight,
        accent = RivalCrimson
    )
}

private fun DrawScope.drawGoalCage(isLeft: Boolean, ripple: Float, accent: Color) {
    val gTop = PitchConfig.GOAL_TOP
    val gBottom = PitchConfig.GOAL_BOTTOM
    val gHeight = gBottom - gTop
    val depth = PitchConfig.GOAL_DEPTH
    val wave = sin(ripple * 18f) * ripple * 11f
    val leftX = if (isLeft) -depth - abs(wave) else PitchConfig.WIDTH
    val cageW = depth + abs(wave)

    // Cage floor
    drawRect(
        color = accent.copy(alpha = 0.14f),
        topLeft = Offset(leftX, gTop),
        size = Size(cageW, gHeight)
    )

    // Pixel net grid
    val step = 14f
    var nx = leftX
    while (nx <= leftX + cageW) {
        drawLine(
            color = PixelSilver.copy(alpha = 0.42f),
            start = Offset(nx, gTop),
            end = Offset(nx, gBottom),
            strokeWidth = 1.5f
        )
        nx += step
    }
    var ny = gTop
    while (ny <= gBottom) {
        drawLine(
            color = PixelSilver.copy(alpha = 0.42f),
            start = Offset(leftX, ny),
            end = Offset(leftX + cageW, ny),
            strokeWidth = 1.5f
        )
        ny += step
    }

    // Outer goal frame
    drawRect(
        color = PixelWhite,
        topLeft = Offset(leftX, gTop),
        size = Size(cageW, gHeight),
        style = Stroke(width = 4f)
    )

    // Goalposts
    val postX = if (isLeft) 0f else PitchConfig.WIDTH
    drawRect(color = accent, topLeft = Offset(postX - 5f, gTop - 5f), size = Size(10f, 10f))
    drawRect(color = accent, topLeft = Offset(postX - 5f, gBottom - 5f), size = Size(10f, 10f))
}

private fun DrawScope.drawParticles(particles: List<PixelParticle>) {
    for (p in particles) {
        val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
        val half = p.size / 2f
        drawRect(
            color = p.color.copy(alpha = alpha),
            topLeft = Offset(p.x - half, p.y - half),
            size = Size(p.size, p.size)
        )
        if (p.kind == ParticleKind.PUZZLE_SHARD) {
            drawRect(
                color = PixelWhite.copy(alpha = alpha * 0.7f),
                topLeft = Offset(p.x - half * 0.4f, p.y - half * 0.4f),
                size = Size(p.size * 0.5f, p.size * 0.5f)
            )
        }
    }
}

private fun DrawScope.drawEntitiesDepthSorted(state: MatchState) {
    val sortedPlayers = state.players.sortedBy { it.y }
    val ball = state.ball
    var ballDrawn = false

    for (p in sortedPlayers) {
        if (!ballDrawn && ball.y < p.y) {
            drawBall(ball)
            ballDrawn = true
        }
        drawPlayer(p, state.isFlowActive && p.isControlled)
    }
    if (!ballDrawn) {
        drawBall(ball)
    }
}

private fun DrawScope.drawPlayer(p: PlayerEntity, flowAura: Boolean) {
    val pxSize = 2.08f
    // Ground shadow
    drawOval(
        color = PixelOutline.copy(alpha = 0.55f),
        topLeft = Offset(p.x - 13f, p.y + 3f),
        size = Size(26f, 8f)
    )

    // Active player target ring & overhead arrow
    if (p.isControlled) {
        val ringColor = if (flowAura) FlowGold else p.auraColor
        drawOval(
            color = ringColor.copy(alpha = 0.85f),
            topLeft = Offset(p.x - 17f, p.y + 1f),
            size = Size(34f, 11f),
            style = Stroke(width = 2.5f)
        )
        val topY = p.y - 47f
        drawRect(color = ringColor, topLeft = Offset(p.x - 5f, topY), size = Size(10f, 4f))
        drawRect(color = ringColor, topLeft = Offset(p.x - 3f, topY + 4f), size = Size(6f, 3f))
        drawRect(color = ringColor, topLeft = Offset(p.x - 1.5f, topY + 7f), size = Size(3f, 2f))
    }

    if (flowAura) {
        drawRect(
            color = p.auraColor.copy(alpha = 0.28f),
            topLeft = Offset(p.x - 19f, p.y - 40f),
            size = Size(38f, 44f)
        )
    }

    val alpha = if (p.stunTimer > 0f && ((p.stunTimer * 18f).toInt() % 2 == 0)) 0.45f else 1f
    val moving = kotlin.math.hypot(p.vx, p.vy) > 18f

    PixelSprites.drawPlayerSprite(
        scope = this,
        centerX = p.x,
        centerY = p.y,
        pixelSize = pxSize,
        facingRight = p.facingRight,
        animPhase = p.animPhase,
        isMoving = moving,
        isKicking = p.kickAnimTimer > 0f,
        isKeeper = p.role == PlayerRole.GOALKEEPER,
        hairColor = p.hairColor,
        hairShade = p.hairShade,
        jerseyPrimary = p.jerseyPrimary,
        jerseyAccent = p.jerseyAccent,
        skinColor = p.skinColor,
        cleatsColor = p.auraColor,
        hairStyle = p.hairStyle,
        alpha = alpha
    )

    if (p.stunTimer > 0f) {
        drawRect(color = FlowGold, topLeft = Offset(p.x - 9f, p.y - 42f), size = Size(4f, 4f))
        drawRect(color = FlowGold, topLeft = Offset(p.x + 5f, p.y - 44f), size = Size(4f, 4f))
    }
}

private fun DrawScope.drawBall(ball: BallEntity) {
    val shadowScale = (1f - ball.z / 120f).coerceIn(0.5f, 1f)
    drawOval(
        color = PixelOutline.copy(alpha = 0.55f),
        topLeft = Offset(ball.x - 8f * shadowScale, ball.y + 2f),
        size = Size(16f * shadowScale, 6f * shadowScale)
    )

    val drawY = ball.y - ball.z * 0.55f
    val tint = when {
        ball.isSuperShot -> ball.trailColor
        ball.isDirectShotEligible -> DirectLime
        else -> null
    }
    if (tint != null) {
        drawCircle(
            color = tint.copy(alpha = 0.28f),
            radius = 13f,
            center = Offset(ball.x, drawY)
        )
    }
    PixelSprites.drawBallSprite(
        scope = this,
        centerX = ball.x,
        centerY = drawY,
        pixelSize = 2.2f,
        rotationPhase = ball.rotation.toInt(),
        tintGlow = tint
    )
}

private fun DrawScope.drawShotChargeBar(state: MatchState) {
    if (!state.isChargingShot) return
    val ctrl = state.players.firstOrNull { it.isControlled } ?: return
    val barW = 42f
    val barH = 7f
    val left = ctrl.x - barW / 2f
    val top = ctrl.y - 56f
    drawRect(color = PixelOutline, topLeft = Offset(left - 2f, top - 2f), size = Size(barW + 4f, barH + 4f))
    val fillColor = if (state.shotCharge > 0.78f) FlowGold else DirectLime
    drawRect(color = fillColor, topLeft = Offset(left, top), size = Size(barW * state.shotCharge, barH))
}
