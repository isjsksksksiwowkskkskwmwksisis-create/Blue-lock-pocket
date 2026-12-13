package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.model.MatchPhase
import com.example.game.model.MatchState
import com.example.game.model.SkillId
import com.example.game.model.TeamSide
import com.example.ui.canvas.PitchCanvas
import com.example.ui.canvas.PitchRadarMinimap
import com.example.ui.theme.*
import kotlin.math.hypot

@Composable
fun MatchScreen(
    state: MatchState,
    isMuted: Boolean,
    onJoystickMove: (Float, Float) -> Unit,
    onShootPress: () -> Unit,
    onShootRelease: () -> Unit,
    onDribble: () -> Unit,
    onPassOrSwitch: () -> Unit,
    onDashOrTackle: () -> Unit,
    onFlowActivate: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onForfeit: () -> Unit,
    onToggleMute: () -> Unit
) {
    BackHandler {
        if (state.phase == MatchPhase.PAUSED) onResume() else onPause()
    }

    val ctrl = state.players.firstOrNull { it.isControlled }
    val userHasBall = ctrl != null && state.ball.ownerId == ctrl.id
    val volleyReach = when {
        SkillId.METAVISION_SCAN in state.equippedSkills && SkillId.ZERO_TRAP_VOLLEY in state.equippedSkills -> 82f
        SkillId.METAVISION_SCAN in state.equippedSkills || SkillId.ZERO_TRAP_VOLLEY in state.equippedSkills -> 70f
        else -> 58f
    }
    val canDirectVolley = ctrl != null &&
        !userHasBall &&
        state.ball.ownerId == null &&
        hypot(ctrl.x - state.ball.x, ctrl.y - state.ball.y) < volleyReach
    val myTeam = ctrl?.team ?: TeamSide.BLUE_LOCK
    val teamHasBall = state.players.any { it.id == state.ball.ownerId && it.team == myTeam }
    val allyHasBall = teamHasBall && !userHasBall
    val passOrCallEnabled = userHasBall || allyHasBall
    val flowReady = !state.isFlowActive && state.egoGauge >= 99.5f
    val dribbleReady = (ctrl?.dribbleCooldown ?: 0f) <= 0f

    Box(modifier = Modifier.fillMaxSize().background(PitchVoid)) {
        // 1. Live 60FPS Pixel Pitch
        PitchCanvas(state = state, modifier = Modifier.fillMaxSize())

        // 2. Top Arcade HUD inside safe areas
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            // Ego Flow Gauge (Left)
            Column(
                modifier = Modifier
                    .background(PanelNavy.copy(alpha = 0.88f))
                    .border(2.dp, if (state.isFlowActive) FlowGold else if (flowReady) DirectLime else TurfGlowLine)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (state.isFlowActive) "FLOW ACTIVE!" else if (flowReady) "FLOW READY!" else "EGO FLOW",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (state.isFlowActive || flowReady) FlowGold else EgoCyan
                    )
                    Text(
                        text = if (state.isFlowActive) "${state.flowTimer.toInt() + 1}s" else "${state.egoGauge.toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = PixelWhite
                    )
                }
                val fillFraction = if (state.isFlowActive) (state.flowTimer / 8f).coerceIn(0f, 1f) else (state.egoGauge / 100f).coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .width(136.dp)
                        .height(10.dp)
                        .background(PitchVoid)
                        .border(1.dp, TurfGlowLine)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(fillFraction)
                            .background(if (state.isFlowActive) FlowGold else state.selectedStriker.auraColor)
                    )
                }
            }

            // Center Scoreboard + Timer + Compact Radar Minimap
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .background(PanelNavy.copy(alpha = 0.92f))
                        .border(2.dp, EgoCyan)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "BLUE",
                        style = MaterialTheme.typography.labelSmall,
                        color = EgoCyan
                    )
                    Text(
                        text = "${state.blueScore}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = PixelWhite
                    )
                    Box(
                        modifier = Modifier
                            .background(PitchVoid)
                            .border(1.dp, TurfGlowLine)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        val secs = state.timeRemaining.toInt().coerceAtLeast(0)
                        val mm = secs / 60
                        val ss = secs % 60
                        Text(
                            text = "%d:%02d".format(mm, ss),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (secs <= 10) RivalCrimson else FlowGold
                        )
                    }
                    Text(
                        text = "${state.rivalScore}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = PixelWhite
                    )
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "RIVAL",
                            style = MaterialTheme.typography.labelSmall,
                            color = RivalCrimson
                        )
                        Text(
                            text = if (state.isOnlineMatch) {
                                if (myTeam == TeamSide.RIVAL) "PVP (YOU)" else "ONLINE PVP"
                            } else state.difficulty.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp),
                            color = if (state.isOnlineMatch) DirectLime else state.difficulty.accentColor
                        )
                    }
                }

                PitchRadarMinimap(
                    state = state,
                    modifier = Modifier
                        .width(104.dp)
                        .height(58.dp)
                )
            }

            // Right Utility Controls (Mute + Pause)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(
                    onClick = onToggleMute,
                    modifier = Modifier
                        .testTag("match_mute_button")
                        .minimumInteractiveComponentSize()
                        .background(PanelNavy.copy(alpha = 0.88f))
                        .border(2.dp, TurfGlowLine)
                ) {
                    Icon(
                        imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "Toggle Sound",
                        tint = EgoCyan
                    )
                }
                IconButton(
                    onClick = onPause,
                    modifier = Modifier
                        .testTag("match_pause_button")
                        .minimumInteractiveComponentSize()
                        .background(PanelNavy.copy(alpha = 0.88f))
                        .border(2.dp, TurfGlowLine)
                ) {
                    Icon(
                        imageVector = Icons.Default.Pause,
                        contentDescription = "Pause Match",
                        tint = PixelWhite
                    )
                }
            }
        }

        // 3. Dramatic Anime/Pixel Cut-In Banner
        val cutIn = state.cutIn
        AnimatedVisibility(
            visible = cutIn != null,
            enter = slideInHorizontally(initialOffsetX = { -it }) + fadeIn(),
            exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 66.dp)
        ) {
            if (cutIn != null) {
                Row(
                    modifier = Modifier
                        .background(PitchVoid.copy(alpha = 0.94f))
                        .border(3.dp, cutIn.accentColor)
                        .padding(horizontal = 24.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .background(cutIn.accentColor)
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = cutIn.title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = cutIn.accentColor
                        )
                        Text(
                            text = cutIn.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = PixelWhite
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .background(cutIn.accentColor)
                    )
                }
            }
        }

        // 4. Bottom Dual-Thumb Controls inside safe areas
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            // Left Thumb: Tactile Pixel Joystick
            PixelJoystick(
                accentColor = state.selectedStriker.auraColor,
                onMove = onJoystickMove,
                modifier = Modifier.testTag("pixel_joystick")
            )

            // Right Thumb: Ergonomic 4-button Action Cluster
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // FLOW Trigger Button
                    ActionPadButton(
                        label = if (state.isFlowActive) "FLOW!" else "FLOW",
                        bgColor = if (flowReady) FlowGold else if (state.isFlowActive) EgoCyan else PanelNavy.copy(alpha = 0.72f),
                        textColor = if (flowReady || state.isFlowActive) PitchVoid else PixelMuted,
                        borderColor = if (flowReady) PixelWhite else TurfGlowLine,
                        enabled = flowReady,
                        onTap = onFlowActivate,
                        tag = "btn_flow",
                        sizeDp = 56
                    )

                    // DASH / STEAL Button
                    ActionPadButton(
                        label = if (userHasBall) "DASH" else "STEAL",
                        bgColor = PanelNavyElevated.copy(alpha = 0.88f),
                        textColor = FlowGold,
                        borderColor = FlowGold,
                        enabled = true,
                        onTap = onDashOrTackle,
                        tag = "btn_dash",
                        sizeDp = 58
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    // DRIBBLE Feint Button
                    ActionPadButton(
                        label = "DRIBBLE",
                        bgColor = if (dribbleReady) PanelNavyElevated.copy(alpha = 0.94f) else PanelNavy.copy(alpha = 0.65f),
                        textColor = if (dribbleReady) DirectLime else PixelMuted,
                        borderColor = if (dribbleReady) DirectLime else TurfGlowLine,
                        enabled = dribbleReady,
                        onTap = onDribble,
                        tag = "btn_dribble",
                        sizeDp = 62
                    )

                    // PASS / CALL PASS Button (never switches players)
                    ActionPadButton(
                        label = when {
                            userHasBall -> "PASS"
                            allyHasBall -> "CALL"
                            else -> "PASS"
                        },
                        bgColor = if (passOrCallEnabled) LockCobalt.copy(alpha = 0.9f) else PanelNavy.copy(alpha = 0.6f),
                        textColor = if (passOrCallEnabled) PixelWhite else PixelMuted,
                        borderColor = if (passOrCallEnabled) EgoCyan else TurfGlowLine,
                        enabled = passOrCallEnabled,
                        onTap = onPassOrSwitch,
                        tag = "btn_pass",
                        sizeDp = 62
                    )

                    // SHOOT / DIRECT VOLLEY Hold-Release Button
                    HoldActionPadButton(
                        label = if (canDirectVolley) "VOLLEY!" else "SHOOT",
                        bgColor = if (canDirectVolley) DirectLime else EgoCyan.copy(alpha = 0.92f),
                        textColor = PitchVoid,
                        borderColor = PixelWhite,
                        onPress = onShootPress,
                        onRelease = onShootRelease,
                        tag = "btn_shoot",
                        sizeDp = 74
                    )
                }
            }
        }

        // 5. Pause Overlay
        if (state.phase == MatchPhase.PAUSED) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(PitchVoid.copy(alpha = 0.78f)),
                contentAlignment = Alignment.Center
            ) {
                PixelPanel(
                    borderColor = EgoCyan,
                    contentPadding = PaddingValues(24.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.width(280.dp)
                    ) {
                        Text(
                            text = "MATCH PAUSED",
                            style = MaterialTheme.typography.headlineMedium,
                            color = EgoCyan
                        )
                        PixelButton(
                            text = "RESUME",
                            onClick = onResume,
                            tag = "resume_match_button",
                            containerColor = EgoCyan,
                            contentColor = PitchVoid,
                            modifier = Modifier.fillMaxWidth()
                        )
                        PixelButton(
                            text = "CHANGE EGOIST",
                            onClick = onForfeit,
                            tag = "forfeit_match_button",
                            containerColor = PanelNavyElevated,
                            contentColor = RivalCrimson,
                            borderColor = RivalCrimson,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PixelJoystick(
    accentColor: Color,
    onMove: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    val padRadiusPx = remember { mutableFloatStateOf(1f) }

    Box(
        modifier = modifier
            .size(134.dp)
            .pointerInput(Unit) {
                val maxR = size.width * 0.36f
                padRadiusPx.floatValue = maxR
                detectDragGestures(
                    onDragStart = { start ->
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val delta = start - center
                        val dist = hypot(delta.x, delta.y)
                        val clamped = if (dist > maxR && dist > 0f) delta * (maxR / dist) else delta
                        knobOffset = clamped
                        onMove(clamped.x / maxR, clamped.y / maxR)
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val delta = change.position - center
                        val dist = hypot(delta.x, delta.y)
                        val clamped = if (dist > maxR && dist > 0f) delta * (maxR / dist) else delta
                        knobOffset = clamped
                        onMove(clamped.x / maxR, clamped.y / maxR)
                    },
                    onDragEnd = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDragCancel = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val baseR = size.minDimension * 0.44f
            drawCircle(
                color = PanelNavy.copy(alpha = 0.58f),
                radius = baseR,
                center = c
            )
            drawCircle(
                color = accentColor.copy(alpha = 0.65f),
                radius = baseR,
                center = c,
                style = Stroke(width = 3f)
            )
            // Pixel crosshairs
            drawRect(
                color = TurfGlowLine.copy(alpha = 0.6f),
                topLeft = Offset(c.x - 2f, c.y - baseR * 0.55f),
                size = Size(4f, baseR * 1.1f)
            )
            drawRect(
                color = TurfGlowLine.copy(alpha = 0.6f),
                topLeft = Offset(c.x - baseR * 0.55f, c.y - 2f),
                size = Size(baseR * 1.1f, 4f)
            )
            // Crisp knob
            val knobPos = c + knobOffset
            drawCircle(
                color = accentColor.copy(alpha = 0.9f),
                radius = 22.dp.toPx(),
                center = knobPos
            )
            drawCircle(
                color = PixelWhite,
                radius = 22.dp.toPx(),
                center = knobPos,
                style = Stroke(width = 2.5f)
            )
        }
    }
}

@Composable
private fun ActionPadButton(
    label: String,
    bgColor: Color,
    textColor: Color,
    borderColor: Color,
    enabled: Boolean,
    onTap: () -> Unit,
    tag: String,
    sizeDp: Int
) {
    Box(
        modifier = Modifier
            .testTag(tag)
            .size(sizeDp.dp)
            .background(bgColor)
            .border(2.dp, borderColor)
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures(onTap = { onTap() })
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
            color = textColor
        )
    }
}

@Composable
private fun HoldActionPadButton(
    label: String,
    bgColor: Color,
    textColor: Color,
    borderColor: Color,
    onPress: () -> Unit,
    onRelease: () -> Unit,
    tag: String,
    sizeDp: Int
) {
    Box(
        modifier = Modifier
            .testTag(tag)
            .size(sizeDp.dp)
            .background(bgColor)
            .border(3.dp, borderColor)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        onPress()
                        tryAwaitRelease()
                        onRelease()
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = textColor
        )
    }
}
