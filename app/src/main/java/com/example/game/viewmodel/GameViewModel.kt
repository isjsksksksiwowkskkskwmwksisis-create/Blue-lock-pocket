package com.example.game.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.game.audio.RetroSoundEngine
import com.example.game.data.ShopRepository
import com.example.game.engine.InputSnapshot
import com.example.game.engine.SoccerEngine
import com.example.game.model.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class GameRoute {
    TITLE,
    SELECT,
    SHOP,
    MATCH,
    RESULT,
    ONLINE
}

data class GameUiState(
    val route: GameRoute = GameRoute.TITLE,
    val shopReturnRoute: GameRoute = GameRoute.SELECT,
    val selectedStriker: StrikerProfile = StrikerRoster.all.first(),
    val selectedMode: MatchMode = MatchMode.SELECTION_3V3,
    val selectedDifficulty: OpponentDifficulty = OpponentDifficulty.MEDIUM,
    val inventory: PlayerInventory = PlayerInventory(),
    val lastMatchCoinsEarned: Int = 0,
    val isMuted: Boolean = false,
    val matchState: MatchState = MatchState()
)

class GameViewModel(
    private val shopRepository: ShopRepository? = null
) : ViewModel() {
    private val sound = RetroSoundEngine()
    private val engine = SoccerEngine(sound)

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    @Volatile
    private var currentInput = InputSnapshot()

    private var loopJob: Job? = null

    init {
        if (shopRepository != null) {
            viewModelScope.launch {
                shopRepository.inventoryFlow.collect { inv ->
                    _uiState.update { it.copy(inventory = inv) }
                }
            }
        }
    }

    fun openSelectScreen() {
        sound.playUiClick()
        _uiState.update { it.copy(route = GameRoute.SELECT) }
    }

    fun openOnlineScreen() {
        sound.playUiClick()
        _uiState.update { it.copy(route = GameRoute.ONLINE) }
    }

    fun openShop(fromRoute: GameRoute = _uiState.value.route) {
        sound.playUiClick()
        _uiState.update {
            it.copy(
                shopReturnRoute = if (fromRoute == GameRoute.SHOP) it.shopReturnRoute else fromRoute,
                route = GameRoute.SHOP
            )
        }
    }

    fun closeShop() {
        sound.playUiClick()
        _uiState.update { it.copy(route = it.shopReturnRoute) }
    }

    fun backToTitle() {
        stopLoop()
        sound.playUiClick()
        _uiState.update { it.copy(route = GameRoute.TITLE) }
    }

    fun selectStriker(striker: StrikerProfile) {
        sound.playUiClick()
        _uiState.update { it.copy(selectedStriker = striker) }
    }

    fun selectMode(mode: MatchMode) {
        sound.playUiClick()
        _uiState.update { it.copy(selectedMode = mode) }
    }

    fun selectDifficulty(difficulty: OpponentDifficulty) {
        sound.playUiClick()
        _uiState.update { it.copy(selectedDifficulty = difficulty) }
    }

    fun buySkill(skill: ShopSkill) {
        val inv = _uiState.value.inventory
        if (skill.id in inv.ownedSkillIds || inv.egoCoins < skill.price) return
        sound.playPurchase()
        if (shopRepository != null) {
            viewModelScope.launch { shopRepository.buySkill(skill) }
        } else {
            val newOwned = inv.ownedSkillIds + skill.id
            val newEquipped = if (inv.equippedSkillIds.size < SkillCatalog.MAX_EQUIPPED) {
                inv.equippedSkillIds + skill.id
            } else inv.equippedSkillIds
            _uiState.update {
                it.copy(
                    inventory = inv.copy(
                        egoCoins = inv.egoCoins - skill.price,
                        ownedSkillIds = newOwned,
                        equippedSkillIds = newEquipped
                    )
                )
            }
        }
    }

    fun toggleEquipSkill(skillId: SkillId) {
        val inv = _uiState.value.inventory
        if (skillId !in inv.ownedSkillIds) return
        sound.playUiClick()
        if (shopRepository != null) {
            viewModelScope.launch { shopRepository.toggleEquip(skillId) }
        } else {
            val newEquipped = if (skillId in inv.equippedSkillIds) {
                inv.equippedSkillIds - skillId
            } else if (inv.equippedSkillIds.size < SkillCatalog.MAX_EQUIPPED) {
                inv.equippedSkillIds + skillId
            } else inv.equippedSkillIds
            _uiState.update { it.copy(inventory = inv.copy(equippedSkillIds = newEquipped)) }
        }
    }

    fun toggleMute() {
        val nextMute = !_uiState.value.isMuted
        sound.isMuted = nextMute
        _uiState.update { it.copy(isMuted = nextMute) }
    }

    fun startMatch() {
        sound.playWhistle()
        val ui = _uiState.value
        val initial = engine.createInitialState(
            striker = ui.selectedStriker,
            mode = ui.selectedMode,
            equippedSkills = ui.inventory.equippedSkillIds,
            difficulty = ui.selectedDifficulty
        )
        currentInput = InputSnapshot()
        _uiState.update {
            it.copy(
                route = GameRoute.MATCH,
                lastMatchCoinsEarned = 0,
                matchState = initial
            )
        }
        startLoop()
    }

    fun pauseMatch() {
        sound.playUiClick()
        _uiState.update { ui ->
            if (ui.matchState.phase == MatchPhase.PLAYING || ui.matchState.phase == MatchPhase.KICKOFF) {
                ui.copy(matchState = ui.matchState.copy(phase = MatchPhase.PAUSED))
            } else ui
        }
    }

    fun resumeMatch() {
        sound.playUiClick()
        _uiState.update { ui ->
            if (ui.matchState.phase == MatchPhase.PAUSED) {
                ui.copy(matchState = ui.matchState.copy(phase = MatchPhase.PLAYING))
            } else ui
        }
    }

    fun forfeitToSelect() {
        stopLoop()
        sound.playUiClick()
        _uiState.update { it.copy(route = GameRoute.SELECT) }
    }

    fun updateJoystick(x: Float, y: Float) {
        currentInput = InputSnapshot(x.coerceIn(-1f, 1f), y.coerceIn(-1f, 1f))
    }

    fun onShootPress() {
        _uiState.update { ui ->
            ui.copy(matchState = engine.startShotCharge(ui.matchState))
        }
    }

    fun onShootRelease() {
        _uiState.update { ui ->
            ui.copy(matchState = engine.releaseShot(ui.matchState, currentInput))
        }
    }

    fun onDribble() {
        _uiState.update { ui ->
            ui.copy(matchState = engine.triggerDribble(ui.matchState, currentInput))
        }
    }

    fun onPassOrSwitch() {
        _uiState.update { ui ->
            ui.copy(matchState = engine.triggerPassOrSwitch(ui.matchState, currentInput))
        }
    }

    fun onDashOrTackle() {
        _uiState.update { ui ->
            ui.copy(matchState = engine.triggerDashOrTackle(ui.matchState, currentInput))
        }
    }

    fun onFlowActivate() {
        _uiState.update { ui ->
            ui.copy(matchState = engine.triggerFlow(ui.matchState))
        }
    }

    private fun startLoop() {
        stopLoop()
        loopJob = viewModelScope.launch {
            var lastNs = System.nanoTime()
            while (isActive) {
                delay(16L)
                val nowNs = System.nanoTime()
                val dt = ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0.004f, 0.045f)
                lastNs = nowNs

                val current = _uiState.value
                if (current.route != GameRoute.MATCH) break

                val nextMatch = engine.step(current.matchState, currentInput, dt)
                if (nextMatch.phase == MatchPhase.FULL_TIME) {
                    val reward = SkillCatalog.calculateMatchReward(nextMatch)
                    if (shopRepository != null) {
                        launch { shopRepository.awardCoins(reward) }
                    }
                    _uiState.update { ui ->
                        val updatedInv = if (shopRepository == null) {
                            ui.inventory.copy(egoCoins = ui.inventory.egoCoins + reward)
                        } else ui.inventory
                        ui.copy(
                            route = GameRoute.RESULT,
                            lastMatchCoinsEarned = reward,
                            inventory = updatedInv,
                            matchState = nextMatch
                        )
                    }
                    break
                } else {
                    _uiState.update { it.copy(matchState = nextMatch) }
                }
            }
        }
    }

    private fun stopLoop() {
        loopJob?.cancel()
        loopJob = null
    }

    override fun onCleared() {
        super.onCleared()
        stopLoop()
    }
}
