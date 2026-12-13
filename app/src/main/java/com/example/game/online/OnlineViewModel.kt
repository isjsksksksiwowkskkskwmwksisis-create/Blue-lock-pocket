package com.example.game.online

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.game.audio.RetroSoundEngine
import com.example.game.data.ShopRepository
import com.example.game.engine.InputSnapshot
import com.example.game.engine.SoccerEngine
import com.example.game.model.MatchPhase
import com.example.game.model.MatchState
import com.example.game.model.PlayerInventory
import com.example.game.model.StrikerProfile
import com.example.game.model.StrikerRoster
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class OnlineStep {
    LOBBY,
    WAITING_ROOM,
    PLAYING,
    RESULT
}

data class OnlineLobbyUiState(
    val step: OnlineStep = OnlineStep.LOBBY,
    val selectedStriker: StrikerProfile = StrikerRoster.all.first(),
    val selectedMode: OnlineMatchMode = OnlineMatchMode.ONLINE_1V1,
    val roomCodeInput: String = "",
    val activeRoomCode: String? = null,
    val isHost: Boolean = false,
    val isBusy: Boolean = false,
    val statusBanner: String? = null,
    val errorMessage: String? = null,
    val matchState: MatchState = MatchState(),
    val lastCoinsEarned: Int = 0,
    val isMuted: Boolean = false,
    val inventory: PlayerInventory = PlayerInventory()
)

class OnlineViewModel(
    private val user: FirebaseUser,
    private val repository: OnlineMatchRepository,
    private val shopRepository: ShopRepository,
    private val authHelper: AuthHelper,
    initialStriker: StrikerProfile
) : ViewModel() {

    private val sound = RetroSoundEngine()
    private val engine = SoccerEngine(sound)

    val uid: String = user.uid
    val callsign: String = repository.sanitizeDisplayName(user.displayName)

    private val _uiState = MutableStateFlow(
        OnlineLobbyUiState(selectedStriker = initialStriker)
    )
    val uiState: StateFlow<OnlineLobbyUiState> = _uiState.asStateFlow()

    val userStats: StateFlow<OnlineUiState<UserStats>> = repository
        .observeUserStats(uid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), OnlineUiState.Loading)

    val openRooms: StateFlow<OnlineUiState<List<OnlineMatch>>> = repository
        .observeOpenRooms()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), OnlineUiState.Loading)

    @Volatile
    private var localInput = InputSnapshot()

    @Volatile
    private var latestGuestInput = InputSnapshot()

    @Volatile
    private var latestRemoteMatch: OnlineMatch? = null

    private var lastProcessedGuestSeq: Long = 0L
    private var guestActionSeq: Long = 0L
    private var guestChargingShot = false
    private var guestShotCharge = 0f
    private var lastSentJoystickAt = 0L
    private var lastSentMoveX = 0f
    private var lastSentMoveY = 0f
    private var resultRecordedForRoom: String? = null

    private var roomObserverJob: Job? = null
    private var hostLoopJob: Job? = null
    private var guestChargeJob: Job? = null

    init {
        viewModelScope.launch {
            repository.ensureUserStats(user)
        }
        viewModelScope.launch {
            shopRepository.inventoryFlow.collect { inv ->
                _uiState.update { it.copy(inventory = inv) }
            }
        }
    }

    fun selectStriker(striker: StrikerProfile) {
        sound.playUiClick()
        _uiState.update { it.copy(selectedStriker = striker, errorMessage = null) }
    }

    fun selectMode(mode: OnlineMatchMode) {
        sound.playUiClick()
        _uiState.update { it.copy(selectedMode = mode, errorMessage = null) }
    }

    fun updateRoomCodeInput(raw: String) {
        val clean = raw.uppercase().filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(16)
        _uiState.update { it.copy(roomCodeInput = clean, errorMessage = null) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null, statusBanner = null) }
    }

    fun toggleMute() {
        val next = !_uiState.value.isMuted
        sound.isMuted = next
        _uiState.update { it.copy(isMuted = next) }
    }

    fun createRoom() {
        if (_uiState.value.isBusy) return
        sound.playUiClick()
        val ui = _uiState.value
        _uiState.update { it.copy(isBusy = true, errorMessage = null, statusBanner = "Creating match room...") }
        viewModelScope.launch {
            val res = repository.createRoom(
                hostUid = uid,
                hostName = callsign,
                strikerId = ui.selectedStriker.id,
                mode = ui.selectedMode
            )
            res.onSuccess { code ->
                resultRecordedForRoom = null
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        isHost = true,
                        activeRoomCode = code,
                        step = OnlineStep.WAITING_ROOM,
                        statusBanner = "Room $code ready. Waiting for challenger..."
                    )
                }
                startObservingRoom(code, asHost = true)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        statusBanner = null,
                        errorMessage = err.localizedMessage ?: "Failed to create room."
                    )
                }
            }
        }
    }

    fun quickMatch() {
        val roomsState = openRooms.value
        val candidate = (roomsState as? OnlineUiState.Success)
            ?.data
            ?.firstOrNull { it.hostUid != uid && it.status == "waiting" }
        if (candidate != null) {
            joinRoom(candidate.roomCode)
        } else {
            createRoom()
        }
    }

    fun joinRoom(roomCode: String = _uiState.value.roomCodeInput) {
        if (_uiState.value.isBusy) return
        sound.playUiClick()
        val strikerId = _uiState.value.selectedStriker.id
        _uiState.update { it.copy(isBusy = true, errorMessage = null, statusBanner = "Joining room...") }
        viewModelScope.launch {
            val res = repository.joinRoom(
                roomCodeInput = roomCode,
                guestUid = uid,
                guestName = callsign,
                strikerId = strikerId
            )
            res.onSuccess { code ->
                resultRecordedForRoom = null
                guestActionSeq = 0L
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        isHost = false,
                        activeRoomCode = code,
                        step = OnlineStep.WAITING_ROOM,
                        statusBanner = "Connected to $code! Starting kick off..."
                    )
                }
                startObservingRoom(code, asHost = false)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        statusBanner = null,
                        errorMessage = err.localizedMessage ?: "Could not join room."
                    )
                }
            }
        }
    }

    fun cancelWaitingRoom() {
        sound.playUiClick()
        val code = _uiState.value.activeRoomCode
        val isHost = _uiState.value.isHost
        stopMatchSync()
        _uiState.update {
            it.copy(
                step = OnlineStep.LOBBY,
                activeRoomCode = null,
                statusBanner = null,
                errorMessage = null
            )
        }
        if (code != null && isHost) {
            viewModelScope.launch {
                repository.cancelWaitingRoom(code)
            }
        }
    }

    fun forfeitActiveMatch() {
        sound.playUiClick()
        val code = _uiState.value.activeRoomCode
        val isHost = _uiState.value.isHost
        val remote = latestRemoteMatch
        val currentMatch = _uiState.value.matchState
        stopMatchSync()

        if (code != null && remote != null && remote.status != "finished") {
            viewModelScope.launch {
                if (isHost) {
                    repository.updateHostState(
                        matchId = code,
                        state = currentMatch.copy(phase = MatchPhase.FULL_TIME),
                        isFinished = true,
                        winnerUid = remote.guestUid ?: ""
                    )
                } else {
                    repository.forfeitAsGuest(code, remote.hostUid)
                }
            }
        }
        _uiState.update {
            it.copy(
                step = OnlineStep.LOBBY,
                activeRoomCode = null,
                statusBanner = "Left online match."
            )
        }
    }

    fun returnToLobbyFromResult() {
        sound.playUiClick()
        stopMatchSync()
        _uiState.update {
            it.copy(
                step = OnlineStep.LOBBY,
                activeRoomCode = null,
                statusBanner = null,
                errorMessage = null
            )
        }
    }

    fun signOut(onSignedOut: () -> Unit) {
        sound.playUiClick()
        val waitingCode = if (_uiState.value.step == OnlineStep.WAITING_ROOM && _uiState.value.isHost) {
            _uiState.value.activeRoomCode
        } else null

        viewModelScope.launch {
            authHelper.signOut {
                stopMatchSync()
                if (waitingCode != null) {
                    repository.cancelWaitingRoom(waitingCode)
                }
            }
            onSignedOut()
        }
    }

    // --- Live Match Controls ---

    fun updateJoystick(x: Float, y: Float) {
        val cx = x.coerceIn(-1f, 1f)
        val cy = y.coerceIn(-1f, 1f)
        localInput = InputSnapshot(cx, cy)

        val ui = _uiState.value
        if (ui.step == OnlineStep.PLAYING && !ui.isHost) {
            val code = ui.activeRoomCode ?: return
            val now = System.currentTimeMillis()
            val movedEnough = kotlin.math.abs(cx - lastSentMoveX) > 0.14f ||
                kotlin.math.abs(cy - lastSentMoveY) > 0.14f ||
                (cx == 0f && cy == 0f && (lastSentMoveX != 0f || lastSentMoveY != 0f))
            if (movedEnough && now - lastSentJoystickAt >= 75L) {
                lastSentJoystickAt = now
                lastSentMoveX = cx
                lastSentMoveY = cy
                viewModelScope.launch {
                    repository.updateGuestInput(code, cx, cy, guestActionSeq, OnlineActionType.NONE)
                }
            }
        }
    }

    fun onShootPress() {
        val ui = _uiState.value
        if (ui.step != OnlineStep.PLAYING) return
        if (ui.isHost) {
            _uiState.update { it.copy(matchState = engine.startShotCharge(it.matchState)) }
        } else {
            guestChargingShot = true
            guestShotCharge = 0.25f
            guestChargeJob?.cancel()
            guestChargeJob = viewModelScope.launch {
                while (isActive && guestChargingShot) {
                    delay(32L)
                    guestShotCharge = (guestShotCharge + 0.06f).coerceAtMost(1f)
                    _uiState.update { st ->
                        st.copy(matchState = st.matchState.copy(isChargingShot = true, shotCharge = guestShotCharge))
                    }
                }
            }
        }
    }

    fun onShootRelease() {
        val ui = _uiState.value
        if (ui.step != OnlineStep.PLAYING) return
        if (ui.isHost) {
            _uiState.update { it.copy(matchState = engine.releaseShot(it.matchState, localInput)) }
        } else {
            guestChargingShot = false
            guestShotCharge = 0f
            guestChargeJob?.cancel()
            _uiState.update { st ->
                st.copy(matchState = st.matchState.copy(isChargingShot = false, shotCharge = 0f))
            }
            sendGuestAction(OnlineActionType.SHOOT_RELEASE)
        }
    }

    fun onDribble() {
        val ui = _uiState.value
        if (ui.step != OnlineStep.PLAYING) return
        if (ui.isHost) {
            _uiState.update { it.copy(matchState = engine.triggerDribble(it.matchState, localInput)) }
        } else {
            sendGuestAction(OnlineActionType.DRIBBLE)
        }
    }

    fun onPassOrSwitch() {
        val ui = _uiState.value
        if (ui.step != OnlineStep.PLAYING) return
        if (ui.isHost) {
            _uiState.update { it.copy(matchState = engine.triggerPassOrSwitch(it.matchState, localInput)) }
        } else {
            sendGuestAction(OnlineActionType.PASS)
        }
    }

    fun onDashOrTackle() {
        val ui = _uiState.value
        if (ui.step != OnlineStep.PLAYING) return
        if (ui.isHost) {
            _uiState.update { it.copy(matchState = engine.triggerDashOrTackle(it.matchState, localInput)) }
        } else {
            sendGuestAction(OnlineActionType.DASH)
        }
    }

    fun onFlowActivate() {
        val ui = _uiState.value
        if (ui.step != OnlineStep.PLAYING) return
        if (ui.isHost) {
            _uiState.update { it.copy(matchState = engine.triggerFlow(it.matchState)) }
        } else {
            sendGuestAction(OnlineActionType.FLOW)
        }
    }

    private fun sendGuestAction(action: OnlineActionType) {
        val code = _uiState.value.activeRoomCode ?: return
        guestActionSeq += 1L
        val seq = guestActionSeq
        val inp = localInput
        lastSentMoveX = inp.moveX
        lastSentMoveY = inp.moveY
        lastSentJoystickAt = System.currentTimeMillis()
        viewModelScope.launch {
            repository.updateGuestInput(code, inp.moveX, inp.moveY, seq, action)
        }
    }

    private fun startObservingRoom(roomCode: String, asHost: Boolean) {
        roomObserverJob?.cancel()
        roomObserverJob = viewModelScope.launch {
            repository.observeMatch(roomCode).collect { state ->
                when (state) {
                    is OnlineUiState.Loading -> Unit
                    is OnlineUiState.Error -> {
                        _uiState.update { it.copy(errorMessage = state.message) }
                    }
                    is OnlineUiState.Success -> {
                        val match = state.data
                        if (match == null) {
                            if (_uiState.value.step != OnlineStep.LOBBY) {
                                stopMatchSync()
                                _uiState.update {
                                    it.copy(
                                        step = OnlineStep.LOBBY,
                                        activeRoomCode = null,
                                        errorMessage = "Room $roomCode was closed."
                                    )
                                }
                            }
                            return@collect
                        }
                        latestRemoteMatch = match
                        handleRemoteMatchUpdate(match, asHost)
                    }
                }
            }
        }
    }

    private fun handleRemoteMatchUpdate(match: OnlineMatch, asHost: Boolean) {
        if (asHost) {
            latestGuestInput = InputSnapshot(
                match.guestInputX.toFloat().coerceIn(-1f, 1f),
                match.guestInputY.toFloat().coerceIn(-1f, 1f)
            )
            if (match.guestActionSeq > lastProcessedGuestSeq) {
                lastProcessedGuestSeq = match.guestActionSeq
                val action = match.parsedGuestAction()
                if (action != OnlineActionType.NONE && _uiState.value.step == OnlineStep.PLAYING) {
                    _uiState.update { ui ->
                        ui.copy(matchState = engine.applyGuestAction(ui.matchState, action, latestGuestInput))
                    }
                }
            }

            if (match.status == "playing" && _uiState.value.step == OnlineStep.WAITING_ROOM) {
                startHostMatchLoop(match)
            } else if (match.status == "finished" && _uiState.value.step == OnlineStep.PLAYING) {
                // Guest forfeited!
                finalizeOnlineMatch(_uiState.value.matchState.copy(phase = MatchPhase.FULL_TIME), match)
            }
        } else {
            // Guest view
            when (match.status) {
                "playing" -> {
                    val rendered = engine.buildGuestRenderState(
                        online = match,
                        guestEquippedSkills = _uiState.value.inventory.equippedSkillIds,
                        guestChargingShot = guestChargingShot,
                        guestShotCharge = guestShotCharge
                    )
                    _uiState.update {
                        it.copy(
                            step = OnlineStep.PLAYING,
                            matchState = rendered,
                            statusBanner = null
                        )
                    }
                }
                "finished" -> {
                    val rendered = engine.buildGuestRenderState(
                        online = match,
                        guestEquippedSkills = _uiState.value.inventory.equippedSkillIds,
                        guestChargingShot = false,
                        guestShotCharge = 0f
                    ).copy(phase = MatchPhase.FULL_TIME)
                    finalizeOnlineMatch(rendered, match)
                }
            }
        }
    }

    private fun startHostMatchLoop(match: OnlineMatch) {
        sound.playWhistle()
        val hostStriker = StrikerRoster.byId(match.parsedHostStriker())
        val guestStriker = StrikerRoster.byId(match.parsedGuestStriker())
        val initial = engine.createOnlineInitialState(
            hostStriker = hostStriker,
            guestStriker = guestStriker,
            onlineMode = match.parsedMode(),
            equippedSkills = _uiState.value.inventory.equippedSkillIds
        )
        localInput = InputSnapshot()
        latestGuestInput = InputSnapshot()
        lastProcessedGuestSeq = match.guestActionSeq

        _uiState.update {
            it.copy(
                step = OnlineStep.PLAYING,
                matchState = initial,
                lastCoinsEarned = 0,
                statusBanner = null
            )
        }

        hostLoopJob?.cancel()
        hostLoopJob = viewModelScope.launch {
            var lastNs = System.nanoTime()
            var lastSyncAt = 0L
            while (isActive) {
                delay(16L)
                val nowNs = System.nanoTime()
                val dt = ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0.004f, 0.045f)
                lastNs = nowNs

                val current = _uiState.value
                if (current.step != OnlineStep.PLAYING) break

                val nextMatch = engine.step(current.matchState, localInput, dt, latestGuestInput)
                val nowMs = System.currentTimeMillis()
                val phaseChanged = nextMatch.phase != current.matchState.phase ||
                    nextMatch.blueScore != current.matchState.blueScore ||
                    nextMatch.rivalScore != current.matchState.rivalScore

                if (nextMatch.phase == MatchPhase.FULL_TIME) {
                    val winnerUid = when {
                        nextMatch.blueScore > nextMatch.rivalScore -> match.hostUid
                        nextMatch.rivalScore > nextMatch.blueScore -> match.guestUid
                        else -> null
                    }
                    repository.updateHostState(match.roomCode, nextMatch, isFinished = true, winnerUid = winnerUid)
                    finalizeOnlineMatch(nextMatch, match.copy(status = "finished", winnerUid = winnerUid))
                    break
                } else {
                    _uiState.update { it.copy(matchState = nextMatch) }
                    if (phaseChanged || nowMs - lastSyncAt >= 90L) {
                        lastSyncAt = nowMs
                        launch {
                            repository.updateHostState(match.roomCode, nextMatch, isFinished = false, winnerUid = null)
                        }
                    }
                }
            }
        }
    }

    private fun finalizeOnlineMatch(finalState: MatchState, remote: OnlineMatch) {
        hostLoopJob?.cancel()
        guestChargeJob?.cancel()
        guestChargingShot = false

        val isHost = _uiState.value.isHost
        val myGoals = if (isHost) finalState.blueScore else finalState.rivalScore
        val oppGoals = if (isHost) finalState.rivalScore else finalState.blueScore
        val won = if (remote.winnerUid != null) remote.winnerUid == uid else (myGoals > oppGoals)
        val reward = 100 + (if (won) 240 else 40) + myGoals * 85

        val roomKey = remote.roomCode.ifEmpty { _uiState.value.activeRoomCode ?: "online" }
        if (resultRecordedForRoom != roomKey) {
            resultRecordedForRoom = roomKey
            viewModelScope.launch {
                shopRepository.awardCoins(reward)
                repository.recordOnlineMatchResult(
                    uid = uid,
                    displayName = callsign,
                    won = won,
                    goalsFor = myGoals
                )
            }
        }

        _uiState.update {
            it.copy(
                step = OnlineStep.RESULT,
                matchState = finalState,
                lastCoinsEarned = reward
            )
        }
    }

    private fun stopMatchSync() {
        hostLoopJob?.cancel()
        hostLoopJob = null
        roomObserverJob?.cancel()
        roomObserverJob = null
        guestChargeJob?.cancel()
        guestChargeJob = null
        guestChargingShot = false
    }

    override fun onCleared() {
        super.onCleared()
        stopMatchSync()
    }
}
