package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.model.PixelSprites
import com.example.game.model.StrikerProfile
import com.example.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun PixelPanel(
    modifier: Modifier = Modifier,
    borderColor: Color = TurfGlowLine,
    backgroundColor: Color = PanelNavy.copy(alpha = 0.92f),
    contentPadding: PaddingValues = PaddingValues(12.dp),
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .background(backgroundColor, RectangleShape)
            .border(2.dp, borderColor, RectangleShape)
            .padding(2.dp)
            .border(1.dp, borderColor.copy(alpha = 0.35f), RectangleShape)
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun PixelButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tag: String = "pixel_button",
    containerColor: Color = EgoCyan,
    contentColor: Color = PitchVoid,
    borderColor: Color = PixelWhite,
    enabled: Boolean = true,
    minHeight: Dp = 48.dp
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val offsetDp = if (pressed && enabled) 2.dp else 0.dp
    val bg = if (enabled) containerColor else PanelNavy
    val fg = if (enabled) contentColor else PixelMuted
    val brd = if (enabled) borderColor else TurfGlowLine

    Box(
        modifier = modifier
            .testTag(tag)
            .minimumInteractiveComponentSize()
            .heightIn(min = minHeight)
            .offset(y = offsetDp)
            .background(PixelOutline, RectangleShape)
            .padding(bottom = if (pressed) 1.dp else 4.dp, end = if (pressed) 1.dp else 3.dp)
            .background(bg, RectangleShape)
            .border(2.dp, brd, RectangleShape)
            .clip(RectangleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = PixelWhite),
                enabled = enabled,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun PixelStatBar(
    label: String,
    value: Int,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = PixelSilver,
            modifier = Modifier.width(68.dp)
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (i in 1..10) {
                val lit = i <= value
                Box(
                    modifier = Modifier
                        .size(width = 10.dp, height = 10.dp)
                        .background(if (lit) accentColor else PitchVoid)
                        .border(1.dp, if (lit) PixelWhite.copy(alpha = 0.5f) else TurfGlowLine)
                )
            }
        }
    }
}

@Composable
fun PixelSpritePreview(
    striker: StrikerProfile,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
    pixelScale: Float = 4f
) {
    var frame by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(animate, striker.id) {
        if (!animate) return@LaunchedEffect
        while (true) {
            delay(180L)
            frame += 1f
        }
    }

    Canvas(modifier = modifier) {
        val unitScale = pixelScale * 0.78f
        val cx = size.width / 2f
        val cy = size.height * 0.74f

        // Aura glow blocks behind character
        val auraAlpha = if (animate && (frame.toInt() % 2 == 0)) 0.32f else 0.18f
        drawRect(
            color = striker.auraColor.copy(alpha = auraAlpha),
            topLeft = Offset(cx - 8.5f * unitScale, cy - 16.5f * unitScale),
            size = Size(17f * unitScale, 19.5f * unitScale)
        )
        // Shadow
        drawOval(
            color = PixelOutline.copy(alpha = 0.65f),
            topLeft = Offset(cx - 6f * unitScale, cy + 1.5f * unitScale),
            size = Size(12f * unitScale, 3.6f * unitScale)
        )
        PixelSprites.drawPlayerSprite(
            scope = this,
            centerX = cx,
            centerY = cy,
            pixelSize = unitScale,
            facingRight = true,
            animPhase = frame,
            isMoving = animate,
            isKicking = false,
            isKeeper = false,
            hairColor = striker.hairColor,
            hairShade = striker.hairShade,
            jerseyPrimary = striker.jerseyPrimary,
            jerseyAccent = striker.jerseyAccent,
            skinColor = striker.skinColor,
            cleatsColor = striker.auraColor,
            hairStyle = striker.hairStyle
        )
    }
}
