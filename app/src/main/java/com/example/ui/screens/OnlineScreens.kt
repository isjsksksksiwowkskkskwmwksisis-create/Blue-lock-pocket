package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.model.StrikerRoster
import com.example.game.online.OnlineMatch
import com.example.game.online.OnlineMatchMode
import com.example.game.online.OnlineStep
import com.example.game.online.OnlineUiState
import com.example.game.online.OnlineViewModel
import com.example.game.online.UserStats
import com.example.ui.theme.*

@Composable
fun OnlineAuthGateScreen(
    isSigningIn: Boolean,
    errorMessage: String?,
    onSignInClick: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PitchVoid)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .testTag("online_auth_back_button")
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

        PixelPanel(
            borderColor = EgoCyan,
            modifier = Modifier.widthIn(max = 560.dp),
            contentPadding = PaddingValues(24.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Public,
                        contentDescription = null,
                        tint = EgoCyan,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = "BLUE LOCK ONLINE PVP",
                        style = MaterialTheme.typography.headlineMedium,
                        color = EgoCyan
                    )
                }

                Text(
                    text = "Sign in with Google to enter real-time 1v1 & 2v2 matches, host rooms with custom codes, and track your Egoist career record.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = PixelSilver
                )

                if (errorMessage != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(RivalCrimson.copy(alpha = 0.16f))
                            .border(1.dp, RivalCrimson)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = RivalCrimson
                        )
                    }
                }

                if (isSigningIn) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(vertical = 8.dp)
                    ) {
                        CircularProgressIndicator(
                            color = EgoCyan,
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 3.dp
                        )
                        Text(
                            text = "AUTHENTICATING EGOIST...",
                            style = MaterialTheme.typography.labelLarge,
                            color = EgoCyan
                        )
                    }
                } else {
                    PixelButton(
                        text = "SIGN IN WITH GOOGLE",
                        onClick = onSignInClick,
                        tag = "google_sign_in_button",
                        containerColor = EgoCyan,
                        contentColor = PitchVoid,
                        borderColor = PixelWhite,
                        minHeight = 54.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
fun OnlineArenaScreen(
    vm: OnlineViewModel,
    onBackToTitle: () -> Unit,
    onOpenShop: () -> Unit
) {
    val ui by vm.uiState.collectAsStateWithLifecycle()
    val statsState by vm.userStats.collectAsStateWithLifecycle()
    val roomsState by vm.openRooms.collectAsStateWithLifecycle()

    when (ui.step) {
        OnlineStep.LOBBY -> OnlineLobbyContent(
            ui = ui,
            callsign = vm.callsign,
            uid = vm.uid,
            statsState = statsState,
            roomsState = roomsState,
            onBack = onBackToTitle,
            onSignOut = { vm.signOut(onBackToTitle) },
            onSelectStriker = vm::selectStriker,
            onSelectMode = vm::selectMode,
            onRoomCodeChange = vm::updateRoomCodeInput,
            onCreateRoom = vm::createRoom,
            onQuickMatch = vm::quickMatch,
            onJoinCode = { vm.joinRoom() },
            onJoinListedRoom = { vm.joinRoom(it) },
            onDismissError = vm::clearError
        )

        OnlineStep.WAITING_ROOM -> OnlineWaitingRoomScreen(
            roomCode = ui.activeRoomCode ?: "------",
            mode = ui.selectedMode,
            striker = ui.selectedStriker,
            statusBanner = ui.statusBanner,
            errorMessage = ui.errorMessage,
            onCancel = vm::cancelWaitingRoom
        )

        OnlineStep.PLAYING -> MatchScreen(
            state = ui.matchState,
            isMuted = ui.isMuted,
            onJoystickMove = vm::updateJoystick,
            onShootPress = vm::onShootPress,
            onShootRelease = vm::onShootRelease,
            onDribble = vm::onDribble,
            onPassOrSwitch = vm::onPassOrSwitch,
            onDashOrTackle = vm::onDashOrTackle,
            onFlowActivate = vm::onFlowActivate,
            onPause = vm::forfeitActiveMatch,
            onResume = {},
            onForfeit = vm::forfeitActiveMatch,
            onToggleMute = vm::toggleMute
        )

        OnlineStep.RESULT -> ResultScreen(
            state = ui.matchState,
            coinsEarned = ui.lastCoinsEarned,
            onOpenShop = onOpenShop,
            onRematch = vm::returnToLobbyFromResult,
            onChangeStriker = vm::returnToLobbyFromResult,
            viewerIsRival = !ui.isHost
        )
    }
}

@Composable
private fun OnlineLobbyContent(
    ui: com.example.game.online.OnlineLobbyUiState,
    callsign: String,
    uid: String,
    statsState: OnlineUiState<UserStats>,
    roomsState: OnlineUiState<List<OnlineMatch>>,
    onBack: () -> Unit,
    onSignOut: () -> Unit,
    onSelectStriker: (com.example.game.model.StrikerProfile) -> Unit,
    onSelectMode: (OnlineMatchMode) -> Unit,
    onRoomCodeChange: (String) -> Unit,
    onCreateRoom: () -> Unit,
    onQuickMatch: () -> Unit,
    onJoinCode: () -> Unit,
    onJoinListedRoom: (String) -> Unit,
    onDismissError: () -> Unit
) {
    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PitchVoid)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .testTag("online_lobby_back_button")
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
                        text = "ONLINE PVP ARENA",
                        style = MaterialTheme.typography.headlineMedium,
                        color = EgoCyan
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudDone,
                            contentDescription = null,
                            tint = DirectLime,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "EGOIST: $callsign",
                            style = MaterialTheme.typography.labelSmall,
                            color = DirectLime
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Career Stats Badge
                val statsText = when (statsState) {
                    is OnlineUiState.Success -> {
                        val s = statsState.data
                        "W ${s.wins} • L ${s.losses} • G ${s.goalsScored}"
                    }
                    is OnlineUiState.Loading -> "LOADING RECORD..."
                    is OnlineUiState.Error -> "ONLINE READY"
                }
                Box(
                    modifier = Modifier
                        .background(PanelNavy)
                        .border(2.dp, FlowGold)
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = statsText,
                        style = MaterialTheme.typography.labelSmall,
                        color = FlowGold
                    )
                }

                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .testTag("online_sign_out_button")
                        .minimumInteractiveComponentSize()
                        .background(PanelNavy)
                        .border(2.dp, RivalCrimson)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = "Sign Out",
                        tint = RivalCrimson
                    )
                }
            }
        }

        if (ui.errorMessage != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(RivalCrimson.copy(alpha = 0.16f))
                    .border(1.dp, RivalCrimson)
                    .clickable(onClick = onDismissError)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = ui.errorMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = RivalCrimson,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "DISMISS",
                    style = MaterialTheme.typography.labelSmall,
                    color = PixelWhite
                )
            }
        }

        // Main Split: Left = Striker + Mode + Host/QuickMatch, Right = Join Code + Open Rooms
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Left Column: Striker + Mode + Create/Quick Match
            PixelPanel(
                borderColor = ui.selectedStriker.auraColor,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "SELECT YOUR STRIKER",
                        style = MaterialTheme.typography.labelSmall,
                        color = EgoCyan
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(StrikerRoster.all, key = { it.id.name }) { striker ->
                            val selected = striker.id == ui.selectedStriker.id
                            Column(
                                modifier = Modifier
                                    .testTag("online_striker_${striker.id.name.lowercase()}")
                                    .width(78.dp)
                                    .background(if (selected) PanelNavyElevated else PitchVoid)
                                    .border(if (selected) 2.dp else 1.dp, if (selected) striker.auraColor else TurfGlowLine)
                                    .clickable { onSelectStriker(striker) }
                                    .padding(6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                PixelSpritePreview(
                                    striker = striker,
                                    animate = selected,
                                    pixelScale = 2.6f,
                                    modifier = Modifier.size(44.dp, 48.dp)
                                )
                                Text(
                                    text = striker.codeName,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp),
                                    color = if (selected) PixelWhite else PixelSilver,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Mode toggle: 1v1 / 2v2
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OnlineMatchMode.entries.forEach { mode ->
                            val selected = mode == ui.selectedMode
                            Box(
                                modifier = Modifier
                                    .testTag("online_mode_${mode.name.lowercase()}")
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .background(if (selected) PanelNavyElevated else PitchVoid)
                                    .border(2.dp, if (selected) EgoCyan else TurfGlowLine)
                                    .clickable { onSelectMode(mode) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Column {
                                    Text(
                                        text = mode.tag,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp),
                                        color = if (selected) EgoCyan else PixelMuted
                                    )
                                    Text(
                                        text = mode.title,
                                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 11.sp),
                                        color = if (selected) PixelWhite else PixelSilver,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // Primary Actions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PixelButton(
                            text = if (ui.isBusy) "..." else "CREATE ROOM",
                            onClick = onCreateRoom,
                            enabled = !ui.isBusy,
                            tag = "online_create_room_button",
                            containerColor = PanelNavyElevated,
                            contentColor = FlowGold,
                            borderColor = FlowGold,
                            modifier = Modifier.weight(1f)
                        )
                        PixelButton(
                            text = if (ui.isBusy) "..." else "QUICK MATCH",
                            onClick = onQuickMatch,
                            enabled = !ui.isBusy,
                            tag = "online_quick_match_button",
                            containerColor = DirectLime,
                            contentColor = PitchVoid,
                            borderColor = PixelWhite,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Right Column: Join by Code + Live Open Rooms
            PixelPanel(
                borderColor = TurfGlowLine,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = ui.roomCodeInput,
                            onValueChange = onRoomCodeChange,
                            placeholder = {
                                Text(
                                    text = "ROOM CODE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PixelMuted
                                )
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.labelLarge.copy(color = PixelWhite),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = EgoCyan,
                                unfocusedBorderColor = TurfGlowLine,
                                cursorColor = EgoCyan
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("online_room_code_input")
                        )
                        PixelButton(
                            text = "JOIN",
                            onClick = onJoinCode,
                            enabled = !ui.isBusy && ui.roomCodeInput.length >= 4,
                            tag = "online_join_code_button",
                            containerColor = EgoCyan,
                            contentColor = PitchVoid,
                            borderColor = PixelWhite
                        )
                    }

                    Text(
                        text = "OPEN CHALLENGER ROOMS",
                        style = MaterialTheme.typography.labelSmall,
                        color = EgoCyan
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .background(PitchVoid)
                            .border(1.dp, TurfGlowLine)
                            .padding(8.dp)
                    ) {
                        when (roomsState) {
                            is OnlineUiState.Loading -> {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = EgoCyan, modifier = Modifier.size(28.dp))
                                }
                            }
                            is OnlineUiState.Error -> {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text(
                                        text = roomsState.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = RivalCrimson
                                    )
                                }
                            }
                            is OnlineUiState.Success -> {
                                val joinable = roomsState.data.filter { it.hostUid != uid }
                                if (joinable.isEmpty()) {
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.SportsSoccer,
                                                contentDescription = null,
                                                tint = PixelMuted,
                                                modifier = Modifier.size(24.dp)
                                            )
                                            Text(
                                                text = "NO OPEN ROOMS YET",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = PixelSilver
                                            )
                                            Text(
                                                text = "Tap CREATE ROOM or QUICK MATCH to host!",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = PixelMuted
                                            )
                                        }
                                    }
                                } else {
                                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(joinable, key = { it.roomCode }) { room ->
                                            val hostStriker = StrikerRoster.byId(room.parsedHostStriker())
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(PanelNavy)
                                                    .border(1.dp, hostStriker.auraColor.copy(alpha = 0.7f))
                                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "${room.hostName} • ${hostStriker.codeName}",
                                                        style = MaterialTheme.typography.titleMedium,
                                                        color = PixelWhite,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = "${room.parsedMode().tag} • CODE: ${room.roomCode}",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp),
                                                        color = hostStriker.auraColor
                                                    )
                                                }
                                                PixelButton(
                                                    text = "VS",
                                                    onClick = { onJoinListedRoom(room.roomCode) },
                                                    enabled = !ui.isBusy,
                                                    tag = "join_room_${room.roomCode}",
                                                    containerColor = DirectLime,
                                                    contentColor = PitchVoid,
                                                    borderColor = PixelWhite
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnlineWaitingRoomScreen(
    roomCode: String,
    mode: OnlineMatchMode,
    striker: com.example.game.model.StrikerProfile,
    statusBanner: String?,
    errorMessage: String?,
    onCancel: () -> Unit
) {
    BackHandler(onBack = onCancel)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PitchVoid)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        PixelPanel(
            borderColor = striker.auraColor,
            modifier = Modifier.widthIn(max = 520.dp),
            contentPadding = PaddingValues(24.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "${mode.title} • WAITING ROOM",
                    style = MaterialTheme.typography.labelSmall,
                    color = EgoCyan
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    PixelSpritePreview(
                        striker = striker,
                        animate = true,
                        pixelScale = 3.8f,
                        modifier = Modifier.size(72.dp, 84.dp)
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .background(PitchVoid)
                            .border(2.dp, FlowGold)
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = "SHARE ROOM CODE",
                            style = MaterialTheme.typography.labelSmall,
                            color = PixelSilver
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = roomCode,
                            style = MaterialTheme.typography.displayLarge.copy(fontSize = 24.sp),
                            color = FlowGold
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        color = striker.auraColor,
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.5.dp
                    )
                    Text(
                        text = errorMessage ?: statusBanner ?: "Waiting for opponent to join...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (errorMessage != null) RivalCrimson else PixelSilver
                    )
                }

                PixelButton(
                    text = "CANCEL ROOM",
                    onClick = onCancel,
                    tag = "cancel_waiting_room_button",
                    containerColor = PanelNavyElevated,
                    contentColor = RivalCrimson,
                    borderColor = RivalCrimson,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
