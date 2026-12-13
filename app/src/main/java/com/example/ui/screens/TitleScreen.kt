package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.model.StrikerRoster
import com.example.ui.theme.*

@Composable
fun TitleScreen(
    isMuted: Boolean,
    egoCoins: Int,
    onToggleMute: () -> Unit,
    onOpenShop: () -> Unit,
    onOpenOnline: () -> Unit,
    onEnterFacility: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PitchVoid)
    ) {
        // Generated 16-bit Pixel Stadium Art Backdrop
        Image(
            painter = painterResource(id = R.drawable.img_pixel_stadium_bg),
            contentDescription = "Blue Lock Pixel Stadium",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        // Atmospheric cyber gradient overlay for razor-sharp readability
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            PitchVoid.copy(alpha = 0.90f),
                            PitchVoid.copy(alpha = 0.62f),
                            PitchVoid.copy(alpha = 0.88f)
                        )
                    )
                )
        )

        // Safe-area landscape content
        Row(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Hero Branding + Live Pixel Striker Lineup
            Column(
                modifier = Modifier
                    .weight(1.15f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .background(EgoCyan)
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "BLUE LOCK // 16-BIT",
                            style = MaterialTheme.typography.labelSmall,
                            color = PitchVoid
                        )
                    }
                    Text(
                        text = "LANDSCAPE ARCADE",
                        style = MaterialTheme.typography.labelSmall,
                        color = PixelSilver
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "EGO\nSTRIKER",
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 32.sp,
                            lineHeight = 40.sp
                        ),
                        color = PixelWhite
                    )
                    Text(
                        text = "OUTSCORE. DEVOUR. AWAKEN YOUR FLOW.",
                        style = MaterialTheme.typography.titleMedium,
                        color = EgoCyan
                    )
                }

                // Animated 8-striker pixel showcase row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    StrikerRoster.all.forEach { striker ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            PixelSpritePreview(
                                striker = striker,
                                animate = true,
                                pixelScale = 2.4f,
                                modifier = Modifier.size(42.dp, 50.dp)
                            )
                            Text(
                                text = striker.codeName,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 6.sp),
                                color = striker.auraColor,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(20.dp))

            // Right Action & Controls Panel
            Column(
                modifier = Modifier
                    .weight(0.85f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .background(PanelNavy.copy(alpha = 0.9f))
                            .border(2.dp, FlowGold)
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "$egoCoins EG",
                            style = MaterialTheme.typography.labelLarge,
                            color = FlowGold
                        )
                    }
                    IconButton(
                        onClick = onToggleMute,
                        modifier = Modifier
                            .testTag("title_mute_button")
                            .minimumInteractiveComponentSize()
                            .background(PanelNavy.copy(alpha = 0.85f))
                            .border(2.dp, TurfGlowLine)
                    ) {
                        Icon(
                            imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = if (isMuted) "Unmute Sound" else "Mute Sound",
                            tint = EgoCyan
                        )
                    }
                }

                PixelPanel(
                    borderColor = EgoCyan,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.SportsSoccer,
                                contentDescription = null,
                                tint = EgoCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "STRIKER BRIEFING",
                                style = MaterialTheme.typography.titleLarge,
                                color = PixelWhite
                            )
                        }
                        Text(
                            text = "• DRIBBLE: Feint past rivals & stun defenders",
                            style = MaterialTheme.typography.bodyMedium,
                            color = EgoCyan
                        )
                        Text(
                            text = "• SHOOT: Hold to charge • Tap loose ball for DIRECT SHOT!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = DirectLime
                        )
                        Text(
                            text = "• SKILL SHOP: Spend Ego Coins to unlock new weapons!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = FlowGold
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PixelButton(
                        text = stringResource(R.string.skill_shop),
                        onClick = onOpenShop,
                        tag = "title_shop_button",
                        containerColor = PanelNavyElevated,
                        contentColor = FlowGold,
                        borderColor = FlowGold,
                        minHeight = 54.dp,
                        modifier = Modifier.weight(0.9f)
                    )
                    PixelButton(
                        text = stringResource(R.string.online_pvp),
                        onClick = onOpenOnline,
                        tag = "title_online_button",
                        containerColor = PanelNavyElevated,
                        contentColor = DirectLime,
                        borderColor = DirectLime,
                        minHeight = 54.dp,
                        modifier = Modifier.weight(0.95f)
                    )
                    PixelButton(
                        text = stringResource(R.string.kick_off),
                        onClick = onEnterFacility,
                        tag = "enter_facility_button",
                        containerColor = EgoCyan,
                        contentColor = PitchVoid,
                        borderColor = PixelWhite,
                        minHeight = 54.dp,
                        modifier = Modifier.weight(1.0f)
                    )
                }
            }
        }
    }
}
