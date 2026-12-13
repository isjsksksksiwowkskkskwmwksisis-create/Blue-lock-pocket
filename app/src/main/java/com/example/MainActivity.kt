package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.game.data.ShopRepository
import com.example.game.online.AuthHelper
import com.example.game.online.OnlineMatchRepository
import com.example.game.online.OnlineViewModel
import com.example.game.online.findActivity
import com.example.game.viewmodel.GameRoute
import com.example.game.viewmodel.GameViewModel
import com.example.ui.screens.MatchScreen
import com.example.ui.screens.OnlineArenaScreen
import com.example.ui.screens.OnlineAuthGateScreen
import com.example.ui.screens.ResultScreen
import com.example.ui.screens.ShopScreen
import com.example.ui.screens.StrikerSelectScreen
import com.example.ui.screens.TitleScreen
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())

        setContent {
            MyApplicationTheme {
                val appContext = applicationContext
                val authHelper = remember { AuthHelper(appContext) }
                val shopRepo = remember { ShopRepository(appContext) }
                val currentUser by authHelper.authStateFlow().collectAsStateWithLifecycle(
                    initialValue = authHelper.auth.currentUser
                )

                val vm: GameViewModel = viewModel(
                    factory = viewModelFactory {
                        initializer {
                            checkNotNull(this[APPLICATION_KEY])
                            GameViewModel(shopRepo)
                        }
                    }
                )
                val uiState by vm.uiState.collectAsStateWithLifecycle()

                var isSigningIn by remember { mutableStateOf(false) }
                var authError by remember { mutableStateOf<String?>(null) }
                val coroutineScope = rememberCoroutineScope()
                val activity = LocalContext.current.findActivity()

                when (uiState.route) {
                    GameRoute.TITLE -> TitleScreen(
                        isMuted = uiState.isMuted,
                        egoCoins = uiState.inventory.egoCoins,
                        onToggleMute = vm::toggleMute,
                        onOpenShop = { vm.openShop(GameRoute.TITLE) },
                        onOpenOnline = {
                            authError = null
                            vm.openOnlineScreen()
                        },
                        onEnterFacility = vm::openSelectScreen
                    )
                    GameRoute.SELECT -> StrikerSelectScreen(
                        selectedStriker = uiState.selectedStriker,
                        selectedMode = uiState.selectedMode,
                        selectedDifficulty = uiState.selectedDifficulty,
                        egoCoins = uiState.inventory.egoCoins,
                        equippedCount = uiState.inventory.equippedSkillIds.size,
                        onSelectStriker = vm::selectStriker,
                        onSelectMode = vm::selectMode,
                        onSelectDifficulty = vm::selectDifficulty,
                        onOpenShop = { vm.openShop(GameRoute.SELECT) },
                        onStartMatch = vm::startMatch,
                        onBack = vm::backToTitle
                    )
                    GameRoute.SHOP -> ShopScreen(
                        inventory = uiState.inventory,
                        onBuySkill = vm::buySkill,
                        onToggleEquip = vm::toggleEquipSkill,
                        onBack = vm::closeShop
                    )
                    GameRoute.MATCH -> MatchScreen(
                        state = uiState.matchState,
                        isMuted = uiState.isMuted,
                        onJoystickMove = vm::updateJoystick,
                        onShootPress = vm::onShootPress,
                        onShootRelease = vm::onShootRelease,
                        onDribble = vm::onDribble,
                        onPassOrSwitch = vm::onPassOrSwitch,
                        onDashOrTackle = vm::onDashOrTackle,
                        onFlowActivate = vm::onFlowActivate,
                        onPause = vm::pauseMatch,
                        onResume = vm::resumeMatch,
                        onForfeit = vm::forfeitToSelect,
                        onToggleMute = vm::toggleMute
                    )
                    GameRoute.RESULT -> ResultScreen(
                        state = uiState.matchState,
                        coinsEarned = uiState.lastMatchCoinsEarned,
                        onOpenShop = { vm.openShop(GameRoute.RESULT) },
                        onRematch = vm::startMatch,
                        onChangeStriker = vm::openSelectScreen
                    )
                    GameRoute.ONLINE -> {
                        val user = currentUser
                        if (user == null) {
                            OnlineAuthGateScreen(
                                isSigningIn = isSigningIn,
                                errorMessage = authError,
                                onSignInClick = {
                                    if (isSigningIn) return@OnlineAuthGateScreen
                                    val hostActivity = activity
                                    if (hostActivity == null) {
                                        authError = "Unable to launch Google Sign-In from this context."
                                        return@OnlineAuthGateScreen
                                    }
                                    isSigningIn = true
                                    authError = null
                                    coroutineScope.launch {
                                        val res = authHelper.signInWithGoogle(hostActivity)
                                        isSigningIn = false
                                        res.onFailure { err ->
                                            authError = err.localizedMessage ?: "Sign-in failed."
                                        }
                                    }
                                },
                                onBack = vm::backToTitle
                            )
                        } else {
                            key(user.uid) {
                                val onlineVm: OnlineViewModel = viewModel(
                                    key = "online_${user.uid}",
                                    factory = viewModelFactory {
                                        initializer {
                                            OnlineViewModel(
                                                user = user,
                                                repository = OnlineMatchRepository(appContext),
                                                shopRepository = shopRepo,
                                                authHelper = authHelper,
                                                initialStriker = uiState.selectedStriker
                                            )
                                        }
                                    }
                                )
                                OnlineArenaScreen(
                                    vm = onlineVm,
                                    onBackToTitle = vm::backToTitle,
                                    onOpenShop = { vm.openShop(GameRoute.ONLINE) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
