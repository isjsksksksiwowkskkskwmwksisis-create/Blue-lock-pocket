package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.model.MatchMode
import com.example.game.model.OpponentDifficulty
import com.example.game.model.StrikerProfile
import com.example.game.model.StrikerRoster
import com.example.ui.theme.*

@Composable
fun StrikerSelectScreen(
    selectedStriker: StrikerProfile,
    selectedMode: MatchMode,
    selectedDifficulty: OpponentDifficulty,
    egoCoins: Int,
    equippedCount: Int,
    onSelectStriker: (StrikerProfile) -> Unit,
    onSelectMode: (MatchMode) -> Unit,
    onSelectDifficulty: (OpponentDifficulty) -> Unit,
    onOpenShop: () -> Unit,
    onStartMatch: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PitchVoid)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Top Header Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .testTag("select_back_button")
                        .minimumInteractiveComponentSize()
                        .background(PanelNavy)
                        .border(2.dp, TurfGlowLine)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Title",
                        tint = PixelWhite
                    )
                }
                Column {
                    Text(
                        text = "BLUE LOCK SELECTION",
                        style = MaterialTheme.typography.headlineMedium,
                        color = EgoCyan
                    )
                    Text(
                        text = "CHOOSE YOUR EGOIST & TRIAL",
                        style = MaterialTheme.typography.bodyMedium,
                        color = PixelSilver
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PixelButton(
                    text = "SHOP • $egoCoins EG",
                    onClick = onOpenShop,
                    tag = "select_shop_button",
                    containerColor = PanelNavyElevated,
                    contentColor = FlowGold,
                    borderColor = FlowGold
                )

                PixelButton(
                    text = "PLAY MATCH >",
                    onClick = onStartMatch,
                    tag = "start_match_button",
                    containerColor = DirectLime,
                    contentColor = PitchVoid,
                    borderColor = PixelWhite
                )
            }
        }

        // Main Landscape Split: Left = 2x2 Egoists + Modes, Right = Selected Striker Dossier
        Row(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Left Column: Striker Roster 2x2 Grid + Trial Selector
            Column(
                modifier = Modifier
                    .weight(1.1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Scrollable 2-Column Striker Roster Grid (8 Blue Lockers)
                val strikers = StrikerRoster.all
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(strikers, key = { it.id.name }) { striker ->
                        StrikerCard(
                            striker = striker,
                            selected = selectedStriker.id == striker.id,
                            onClick = { onSelectStriker(striker) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(68.dp)
                        )
                    }
                }

                // Trial Mode Selector Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MatchMode.entries.forEach { mode ->
                        val isModeSelected = mode == selectedMode
                        Box(
                            modifier = Modifier
                                .testTag("mode_${mode.name.lowercase()}")
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .background(if (isModeSelected) PanelNavyElevated else PanelNavy)
                                .border(
                                    width = 2.dp,
                                    color = if (isModeSelected) EgoCyan else TurfGlowLine
                                )
                                .clickable { onSelectMode(mode) }
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = mode.tag,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp),
                                    color = if (isModeSelected) EgoCyan else PixelMuted
                                )
                                Text(
                                    text = mode.title,
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 11.sp),
                                    color = if (isModeSelected) PixelWhite else PixelSilver,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Opponent Difficulty Selector Row (EASY / MEDIUM / HARD)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "AI",
                        style = MaterialTheme.typography.labelSmall,
                        color = PixelSilver
                    )
                    OpponentDifficulty.entries.forEach { diff ->
                        val isDiffSelected = diff == selectedDifficulty
                        Box(
                            modifier = Modifier
                                .testTag("difficulty_${diff.name.lowercase()}")
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .background(if (isDiffSelected) PanelNavyElevated else PanelNavy)
                                .border(
                                    width = 2.dp,
                                    color = if (isDiffSelected) diff.accentColor else TurfGlowLine
                                )
                                .clickable { onSelectDifficulty(diff) }
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = diff.label,
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 9.sp),
                                    color = if (isDiffSelected) diff.accentColor else PixelSilver,
                                    maxLines = 1
                                )
                                Text(
                                    text = if (diff == OpponentDifficulty.HARD) "${diff.tag} +40% EG" else diff.tag,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 6.5.sp),
                                    color = if (isDiffSelected) PixelWhite else PixelMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Right Column: Selected Striker Dossier
            PixelPanel(
                borderColor = selectedStriker.auraColor,
                modifier = Modifier
                    .weight(0.9f)
                    .fillMaxHeight()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .background(PitchVoid)
                                .border(2.dp, selectedStriker.auraColor),
                            contentAlignment = Alignment.Center
                        ) {
                            PixelSpritePreview(
                                striker = selectedStriker,
                                animate = true,
                                pixelScale = 3.8f,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .background(selectedStriker.auraColor)
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "#${selectedStriker.jerseyNumber}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PitchVoid
                                    )
                                }
                                Text(
                                    text = selectedStriker.rankTag,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PixelSilver
                                )
                            }
                            Text(
                                text = selectedStriker.fullName,
                                style = MaterialTheme.typography.headlineMedium,
                                color = PixelWhite
                            )
                            Text(
                                text = selectedStriker.quote,
                                style = MaterialTheme.typography.bodyMedium,
                                color = selectedStriker.auraColor
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Stats
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        PixelStatBar("SPEED", selectedStriker.speedStat, selectedStriker.auraColor)
                        PixelStatBar("SHOT", selectedStriker.shotStat, selectedStriker.auraColor)
                        PixelStatBar("DRIBBLE", selectedStriker.dribbleStat, selectedStriker.auraColor)
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Weapon Card + Selected Mode Note
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(PitchVoid)
                            .border(1.dp, selectedStriker.auraColor.copy(alpha = 0.65f))
                            .padding(10.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Bolt,
                                    contentDescription = null,
                                    tint = selectedStriker.auraColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "WEAPON: ${selectedStriker.weaponName}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = selectedStriker.auraColor
                                )
                            }
                            Text(
                                text = selectedStriker.weaponDesc,
                                style = MaterialTheme.typography.bodyMedium,
                                color = PixelSilver
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "EQUIPPED SKILLS: $equippedCount / 3 • ${selectedMode.subtitle}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = EgoCyan
                    )
                }
            }
        }
    }
}

@Composable
private fun StrikerCard(
    striker: StrikerProfile,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .testTag("striker_card_${striker.id.name.lowercase()}")
            .background(if (selected) PanelNavyElevated else PanelNavy)
            .border(
                width = if (selected) 3.dp else 1.5.dp,
                color = if (selected) striker.auraColor else TurfGlowLine
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        PixelSpritePreview(
            striker = striker,
            animate = selected,
            pixelScale = 2.8f,
            modifier = Modifier.size(46.dp, 54.dp)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = striker.codeName,
                    style = MaterialTheme.typography.titleLarge,
                    color = if (selected) PixelWhite else PixelSilver
                )
                Text(
                    text = "#${striker.jerseyNumber}",
                    style = MaterialTheme.typography.labelSmall,
                    color = striker.auraColor
                )
            }
            Text(
                text = striker.weaponName,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                color = striker.auraColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
