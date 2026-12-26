package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.TerraAiViewModel
import com.example.audio.AdaptiveAudioEngine
import com.example.data.TerraRepository
import com.example.firebase.configureAppCheck
import com.example.firebase.signOutUser
import com.example.game.BattleConfig
import com.example.game.BattleMode
import com.example.ui.DataUiState
import com.example.ui.ProgressionViewModel
import com.example.ui.screens.AiStudioScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BattleScreen
import com.example.ui.screens.LabScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.MissionsScreen
import com.example.ui.screens.ShopScreen
import com.example.ui.theme.TerraClashTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

private data class NavDest(val id: String, val label: String, val icon: ImageVector)

private val NAV_DESTS = listOf(
    NavDest("menu", "Trang chủ", Icons.Rounded.Home),
    NavDest("shop", "Cửa hàng", Icons.Rounded.Storefront),
    NavDest("missions", "Nhiệm vụ", Icons.Rounded.CardGiftcard),
    NavDest("lab", "Lab Quái", Icons.Rounded.Science),
    NavDest("ai", "AI Studio", Icons.Rounded.AutoAwesome),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Must configure App Check with launch intent BEFORE setContent, ViewModels, or Firebase ops.
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            TerraClashTheme {
                TerraAppRoot()
            }
        }
    }
}

@Composable
private fun TerraAppRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            TerraAuthenticatedApp(
                uid = user.uid,
                displayName = user.displayName ?: "Chiến Binh Terra",
                photoUrl = user.photoUrl?.toString(),
            )
        }
    }
}

@Composable
private fun TerraAuthenticatedApp(
    uid: String,
    displayName: String,
    photoUrl: String?,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val repository = remember(uid) { TerraRepository(context.applicationContext) }
    val audio = remember(uid) { AdaptiveAudioEngine() }

    val progressionVm: ProgressionViewModel = viewModel(
        key = "prog_$uid",
        factory = viewModelFactory {
            initializer { ProgressionViewModel(repository, audio, displayName, photoUrl) }
        },
    )
    val aiVm: TerraAiViewModel = viewModel(
        key = "ai_$uid",
        factory = viewModelFactory {
            initializer { TerraAiViewModel(context.applicationContext, repository) }
        },
    )

    val profileState by progressionVm.profileState.collectAsState()
    val profile = (profileState as? DataUiState.Success)?.data
    val upgrades by progressionVm.upgradesState.collectAsState()
    val missions by progressionVm.missionsState.collectAsState()
    val labWaves by progressionVm.labWavesState.collectAsState()
    val aiCreations by progressionVm.aiCreationsState.collectAsState()
    val toast by progressionVm.toastMessage.collectAsState()

    var currentTab by remember { mutableStateOf("menu") }
    var selectedMapId by remember { mutableStateOf("meadow") }
    var activeBattle by remember { mutableStateOf<BattleConfig?>(null) }
    var aiInitialTab by remember { mutableIntStateOf(0) }
    var aiPrefillMap by remember { mutableStateOf("meadow") }
    var aiPrefillWave by remember { mutableStateOf("") }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toast) {
        val msg = toast
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            progressionVm.clearToast()
        }
    }

    // Active full-screen 2D Battle Canvas!
    val battleCfg = activeBattle
    if (battleCfg != null) {
        BattleScreen(
            config = battleCfg,
            audio = audio,
            onExit = {
                activeBattle = null
                audio.setMapTheme(selectedMapId, intense = false)
            },
            onRecordResult = { coins, gems, stageCleared, endlessWave, delta ->
                progressionVm.recordBattleResult(coins, gems, stageCleared, endlessWave, delta)
            },
        )
        return
    }

    if (currentTab != "menu") {
        BackHandler { currentTab = "menu" }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 680.dp

        val screenContent: @Composable (Modifier) -> Unit = { mod ->
            when (currentTab) {
                "shop" -> ShopScreen(
                    profile = profile,
                    upgrades = upgrades,
                    onUpgrade = { cat, id, next, c, g -> progressionVm.upgradeEntity(cat, id, next, c, g) },
                    onSelectVisualTier = { cat, id, t, cur -> progressionVm.chooseVisualTier(cat, id, t, cur) },
                    modifier = mod,
                )
                "missions" -> MissionsScreen(
                    profile = profile,
                    missions = missions,
                    todayKey = progressionVm.todayKey(),
                    onClaimMission = { progressionVm.claimMissionReward(it) },
                    onClaimDailyLogin = { c, g -> progressionVm.claimDailyLogin(c, g) },
                    modifier = mod,
                )
                "lab" -> LabScreen(
                    savedPresets = labWaves,
                    onLaunchLabBattle = { mapId, sun, entries ->
                        activeBattle = BattleConfig(
                            mode = BattleMode.LAB,
                            mapId = mapId,
                            labEntries = entries,
                            labStartingSun = sun,
                            plantLevels = progressionVm.plantLevelsMap(),
                            plantVisualTiers = progressionVm.plantVisualMap(),
                            zombieLevels = progressionVm.zombieLevelsMap(),
                            yardLevels = progressionVm.yardLevelsMap(),
                        )
                    },
                    onSavePreset = { n, m, s, e -> progressionVm.saveLabPreset(n, m, s, e) },
                    onDeletePreset = { progressionVm.deleteLabPreset(it) },
                    onAskAiForWave = { mapId, summary ->
                        aiPrefillMap = mapId
                        aiPrefillWave = summary
                        aiInitialTab = 1
                        currentTab = "ai"
                    },
                    modifier = mod,
                )
                "ai" -> AiStudioScreen(
                    aiViewModel = aiVm,
                    audio = audio,
                    plantLevels = progressionVm.plantLevelsMap(),
                    yardLevels = progressionVm.yardLevelsMap(),
                    savedCreations = aiCreations,
                    initialTab = aiInitialTab,
                    prefillMapId = aiPrefillMap,
                    prefillWaveSummary = aiPrefillWave,
                    modifier = mod,
                )
                else -> MainMenuScreen(
                    profile = profile,
                    selectedMapId = selectedMapId,
                    onSelectMap = {
                        selectedMapId = it
                        audio.setMapTheme(it, intense = false)
                    },
                    onStartStage = { st ->
                        activeBattle = BattleConfig(
                            mode = BattleMode.CAMPAIGN,
                            mapId = st.mapId,
                            stage = st,
                            plantLevels = progressionVm.plantLevelsMap(),
                            plantVisualTiers = progressionVm.plantVisualMap(),
                            zombieLevels = progressionVm.zombieLevelsMap(),
                            yardLevels = progressionVm.yardLevelsMap(),
                        )
                    },
                    onStartEndless = { mapId ->
                        activeBattle = BattleConfig(
                            mode = BattleMode.ENDLESS,
                            mapId = mapId,
                            plantLevels = progressionVm.plantLevelsMap(),
                            plantVisualTiers = progressionVm.plantVisualMap(),
                            zombieLevels = progressionVm.zombieLevelsMap(),
                            yardLevels = progressionVm.yardLevelsMap(),
                        )
                    },
                    onOpenTab = {
                        aiInitialTab = 0
                        currentTab = it
                    },
                    onToggleMusic = { progressionVm.toggleMusic() },
                    onSignOut = {
                        audio.stopMusic()
                        signOutUser(credentialManager, scope)
                    },
                    modifier = mod,
                )
            }
        }

        if (isWide) {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing,
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    NavigationRail {
                        NAV_DESTS.forEach { d ->
                            NavigationRailItem(
                                selected = currentTab == d.id,
                                onClick = { currentTab = d.id },
                                icon = { Icon(d.icon, contentDescription = d.label) },
                                label = { Text(d.label) },
                            )
                        }
                    }
                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        screenContent(Modifier.fillMaxSize())
                    }
                }
            }
        } else {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    NavigationBar {
                        NAV_DESTS.forEach { d ->
                            NavigationBarItem(
                                selected = currentTab == d.id,
                                onClick = { currentTab = d.id },
                                icon = { Icon(d.icon, contentDescription = d.label) },
                                label = { Text(d.label) },
                            )
                        }
                    }
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    screenContent(Modifier.fillMaxSize())
                }
            }
        }
    }
}
