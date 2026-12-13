package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.model.MatchState
import com.example.ui.theme.*

@Composable
fun ResultScreen(
    state: MatchState,
    coinsEarned: Int,
    onOpenShop: () -> Unit,
    onRematch: () -> Unit,
    onChangeStriker: () -> Unit,
    viewerIsRival: Boolean = false
) {
    BackHandler(onBack = onChangeStriker)

    val myGoals = if (viewerIsRival) state.rivalScore else state.blueScore
    val oppGoals = if (viewerIsRival) state.blueScore else state.rivalScore
    val won = myGoals > oppGoals
    val draw = myGoals == oppGoals
    val accent = when {
        won -> DirectLime
        draw -> FlowGold
        else -> RivalCrimson
    }
    val headline = when {
        won -> "EGOIST VICTORY!"
        draw -> "DEADLOCK DRAW"
        else -> "DEVOURED..."
    }
    val rank = when {
        won && (state.stats.egoScore >= 1500 || myGoals >= 3) -> "S"
        won && (state.stats.egoScore >= 900 || myGoals >= 2) -> "A"
        won || myGoals >= 2 -> "B"
        else -> "C"
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(PitchVoid)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: Outcome + MVP Striker Sprite + Final Score
        PixelPanel(
            borderColor = accent,
            modifier = Modifier
                .weight(0.95f)
                .fillMaxHeight()
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                Text(
                    text = "${state.mode.title} • ${state.difficulty.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = state.difficulty.accentColor
                )
                Text(
                    text = headline,
                    style = MaterialTheme.typography.headlineLarge,
                    color = accent
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    PixelSpritePreview(
                        striker = state.selectedStriker,
                        animate = won,
                        pixelScale = 4.2f,
                        modifier = Modifier.size(84.dp, 96.dp)
                    )

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "FINAL SCORE",
                            style = MaterialTheme.typography.labelSmall,
                            color = PixelSilver
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "${state.blueScore}",
                                style = MaterialTheme.typography.displayLarge.copy(fontSize = 30.sp),
                                color = EgoCyan
                            )
                            Text(
                                text = "-",
                                style = MaterialTheme.typography.headlineLarge,
                                color = PixelSilver
                            )
                            Text(
                                text = "${state.rivalScore}",
                                style = MaterialTheme.typography.displayLarge.copy(fontSize = 30.sp),
                                color = RivalCrimson
                            )
                        }
                    }
                }

                // Rank Stamp
                Row(
                    modifier = Modifier
                        .background(PitchVoid)
                        .border(2.dp, accent)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "EGO RANK",
                        style = MaterialTheme.typography.labelLarge,
                        color = PixelWhite
                    )
                    Text(
                        text = rank,
                        style = MaterialTheme.typography.headlineLarge,
                        color = accent
                    )
                }
            }
        }

        // Right: Detailed Telemetry + Rematch / Change Striker
        Column(
            modifier = Modifier
                .weight(1.05f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            PixelPanel(
                borderColor = TurfGlowLine,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    Text(
                        text = "MATCH TELEMETRY",
                        style = MaterialTheme.typography.titleLarge,
                        color = EgoCyan
                    )
                    StatRow("COINS EARNED", "+$coinsEarned EG", FlowGold)
                    StatRow("EGO SCORE", "${state.stats.egoScore}", PixelWhite)
                    StatRow("DIRECT SHOTS", "${state.stats.directShots}", DirectLime)
                    StatRow("DRIBBLES", "${state.stats.dribblesCompleted}", EgoCyan)
                    StatRow("PASSES / STEALS", "${state.stats.passesCompleted} / ${state.stats.tacklesWon}", state.selectedStriker.auraColor)
                    StatRow("FLOW AWAKENED", "${state.stats.flowActivations}", FlowGold)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PixelButton(
                    text = stringResource(R.string.skill_shop),
                    onClick = onOpenShop,
                    tag = "result_shop_button",
                    containerColor = PanelNavyElevated,
                    contentColor = FlowGold,
                    borderColor = FlowGold,
                    modifier = Modifier.weight(0.95f)
                )
                PixelButton(
                    text = "ROSTER",
                    onClick = onChangeStriker,
                    tag = "result_change_striker_button",
                    containerColor = PanelNavyElevated,
                    contentColor = PixelWhite,
                    borderColor = TurfGlowLine,
                    modifier = Modifier.weight(0.85f)
                )
                PixelButton(
                    text = stringResource(R.string.play_again),
                    onClick = onRematch,
                    tag = "result_rematch_button",
                    containerColor = EgoCyan,
                    contentColor = PitchVoid,
                    borderColor = PixelWhite,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun StatRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(PitchVoid.copy(alpha = 0.65f))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = PixelSilver
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = valueColor
        )
    }
}
