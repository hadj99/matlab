package com.example

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsMma
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.remote.AuthManager
import com.example.data.remote.configureAppCheck
import com.example.ui.MatLabViewModel
import com.example.ui.screens.CoachAndSyncScreen
import com.example.ui.screens.FormAndPlanScreen
import com.example.ui.screens.LabScreen
import com.example.ui.screens.MoveDetailScreen
import com.example.ui.screens.MoveLibraryScreen
import com.example.ui.screens.TrainDashboardScreen
import com.example.ui.theme.MatLabTheme
import com.example.ui.theme.OptimalGreen
import com.example.ui.theme.StrikingCyan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val ROUTE_TRAIN = "train"
private const val ROUTE_MOVES = "moves"
private const val ROUTE_MOVE_DETAIL = "move_detail/{moveId}"
private const val ROUTE_LAB = "lab"
private const val ROUTE_FORM_PLAN = "form_plan"
private const val ROUTE_COACH = "coach"

private data class TopNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Must initialize App Check before any Compose UI, ViewModel, or Firebase call.
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            MatLabRootApp()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatLabRootApp(
    viewModel: MatLabViewModel = viewModel()
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val profile by viewModel.profileState.collectAsStateWithLifecycle()
    val goals by viewModel.goalsState.collectAsStateWithLifecycle()
    val combos by viewModel.combosState.collectAsStateWithLifecycle()
    val gameplans by viewModel.gameplansState.collectAsStateWithLifecycle()
    val logs by viewModel.logsState.collectAsStateWithLifecycle()
    val masteredCount by viewModel.masteredCountState.collectAsStateWithLifecycle()
    val activeMoveCount by viewModel.activeMoveCountState.collectAsStateWithLifecycle()
    val attemptedMoves by viewModel.attemptedMovesState.collectAsStateWithLifecycle()
    val pendingSyncCount by viewModel.pendingSyncCountState.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUserState.collectAsStateWithLifecycle()
    val allMoves by viewModel.allMovesPicker.collectAsStateWithLifecycle()
    val libraryState by viewModel.libraryState.collectAsStateWithLifecycle()
    val timerState by viewModel.timerState.collectAsStateWithLifecycle()
    val comboVerifyState by viewModel.comboVerifyState.collectAsStateWithLifecycle()
    val coachInsightsState by viewModel.coachInsightsState.collectAsStateWithLifecycle()
    val generatedGameplan by viewModel.generatedGameplan.collectAsStateWithLifecycle()
    val aiGameplanNotesState by viewModel.aiGameplanNotesState.collectAsStateWithLifecycle()
    val coachMessages by viewModel.coachMessages.collectAsStateWithLifecycle()
    val isChatStreaming by viewModel.isChatStreaming.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    var formPlanInitialTab by remember { mutableIntStateOf(0) }
    var coachInitialTab by remember { mutableIntStateOf(0) }
    var formCategory by remember { mutableStateOf("Punch") }
    var formMove by remember { mutableStateOf("Jab / Guard") }

    val triggerGoogleSignIn: () -> Unit = {
        if (activity != null) {
            AuthManager.signInWithGoogle(
                activity = activity,
                scope = scope,
                onAuthSuccess = {
                    viewModel.showBanner("Signed in with Google. Syncing...")
                    viewModel.syncWithCloud()
                },
                onAuthError = { err -> viewModel.showBanner(err) },
                onAuthCancelled = { viewModel.showBanner("Sign-in cancelled. Continuing offline.") }
            )
        }
    }

    // Silent auto sign-in for returning Google users; app runs 100% offline in Guest Mode otherwise
    LaunchedEffect(Unit) {
        AuthManager.attemptAutoSignIn(
            context = context,
            onAuthSuccess = { viewModel.syncWithCloud() },
            onUnauthenticated = { },
            scope = scope
        )
    }

    // Flush queued changes cleanly once signed in
    LaunchedEffect(currentUser?.uid) {
        if (currentUser != null) {
            viewModel.syncWithCloud()
        }
    }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    // SAF zero-permission document launchers for JSON & CSV Backup
    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val json = viewModel.exportJsonBackup()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        }
                    }
                    viewModel.showBanner("JSON backup exported")
                } catch (e: Exception) {
                    viewModel.showBanner("Export failed: ${e.message}")
                }
            }
        }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val csv = viewModel.exportLogsCsv()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(csv.toByteArray(Charsets.UTF_8))
                        }
                    }
                    viewModel.showBanner("Training logs CSV exported")
                } catch (e: Exception) {
                    viewModel.showBanner("CSV export failed: ${e.message}")
                }
            }
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val text = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                    }
                    if (text.isNotBlank()) {
                        viewModel.importJsonBackup(text)
                    } else {
                        viewModel.showBanner("Selected backup file was empty")
                    }
                } catch (e: Exception) {
                    viewModel.showBanner("Import failed: ${e.message}")
                }
            }
        }
    }

    val topNavItems = remember {
        listOf(
            TopNavItem(ROUTE_TRAIN, "Train", Icons.Filled.Home),
            TopNavItem(ROUTE_MOVES, "Moves", Icons.Filled.SportsMma),
            TopNavItem(ROUTE_LAB, "Lab", Icons.Filled.FitnessCenter),
            TopNavItem(ROUTE_FORM_PLAN, "Form/Plan", Icons.Filled.CameraAlt),
            TopNavItem(ROUTE_COACH, "Coach", Icons.Filled.AutoAwesome)
        )
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showTopLevelNav = currentRoute != ROUTE_MOVE_DETAIL

    fun navigateTop(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    MatLabTheme(useDynamicMaterialYou = profile.dynamicMaterialYou) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    if (showTopLevelNav) {
                        TopAppBar(
                            title = { Text("MatLab MMA", style = MaterialTheme.typography.titleLarge) },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background
                            ),
                            actions = {
                                TextButton(
                                    onClick = {
                                        if (currentUser == null) triggerGoogleSignIn() else viewModel.syncWithCloud()
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("topbar_google_signin_button")
                                ) {
                                    Icon(
                                        imageVector = if (currentUser != null) Icons.Filled.CloudDone else Icons.AutoMirrored.Filled.Login,
                                        contentDescription = if (currentUser != null) "Sync cloud data" else "Sign in with Google",
                                        tint = if (currentUser != null) OptimalGreen else StrikingCyan
                                    )
                                    Text(
                                        text = if (currentUser != null) {
                                            if (pendingSyncCount > 0) " Sync ($pendingSyncCount)" else " Synced"
                                        } else {
                                            " Google Login"
                                        },
                                        color = if (currentUser != null) OptimalGreen else StrikingCyan
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        coachInitialTab = 2
                                        navigateTop(ROUTE_COACH)
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("topbar_settings_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Settings,
                                        contentDescription = "Settings and Gemini API Key"
                                    )
                                }
                            }
                        )
                    }
                },
                bottomBar = {
                    if (showTopLevelNav && !useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            topNavItems.forEach { item ->
                                val selected = currentRoute == item.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        if (item.route == ROUTE_COACH) coachInitialTab = 0
                                        navigateTop(item.route)
                                    },
                                    icon = { Icon(item.icon, contentDescription = item.label) },
                                    label = { Text(item.label) },
                                    modifier = Modifier.testTag("nav_${item.route}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (showTopLevelNav && useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            topNavItems.forEach { item ->
                                val selected = currentRoute == item.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        if (item.route == ROUTE_COACH) coachInitialTab = 0
                                        navigateTop(item.route)
                                    },
                                    icon = { Icon(item.icon, contentDescription = item.label) },
                                    label = { Text(item.label) },
                                    modifier = Modifier.testTag("rail_${item.route}")
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = ROUTE_TRAIN,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            composable(ROUTE_TRAIN) {
                                TrainDashboardScreen(
                                    profile = profile,
                                    currentUser = currentUser,
                                    pendingSyncCount = pendingSyncCount,
                                    masteredCount = masteredCount,
                                    activeMoveCount = activeMoveCount,
                                    goals = goals,
                                    attemptedMoves = attemptedMoves,
                                    onQuickGymCheckIn = { viewModel.quickGymCheckIn() },
                                    onToggleSoreArea = { viewModel.toggleSoreArea(it) },
                                    onAddGoal = { t, target, days, cat -> viewModel.saveGoal(t, target, days, cat) },
                                    onIncrementGoal = { viewModel.incrementGoal(it) },
                                    onDeleteGoal = { viewModel.deleteGoal(it) },
                                    onOpenMoves = { navigateTop(ROUTE_MOVES) },
                                    onOpenMoveDetail = { moveId -> navController.navigate("move_detail/$moveId") },
                                    onOpenCombos = { navigateTop(ROUTE_LAB) },
                                    onOpenFormChecker = {
                                        formPlanInitialTab = 0
                                        navigateTop(ROUTE_FORM_PLAN)
                                    },
                                    onGoogleSignIn = triggerGoogleSignIn,
                                    onSyncNow = { viewModel.syncWithCloud() },
                                    onOpenSettings = {
                                        coachInitialTab = 2
                                        navigateTop(ROUTE_COACH)
                                    }
                                )
                            }

                            composable(ROUTE_MOVES) {
                                MoveLibraryScreen(
                                    uiState = libraryState,
                                    activeSoreAreas = profile.soreAreas,
                                    onSearchChange = { viewModel.setSearchQuery(it) },
                                    onStyleSelect = { viewModel.setStyleFilter(it) },
                                    onCategorySelect = { viewModel.setCategoryFilter(it) },
                                    onGoalStatusSelect = { viewModel.setGoalStatusFilter(it) },
                                    onSortSelect = { viewModel.setSortOption(it) },
                                    onLoadMore = { viewModel.loadMoves(reset = false) },
                                    onMoveClick = { moveId -> navController.navigate("move_detail/$moveId") }
                                )
                            }

                            composable(
                                route = ROUTE_MOVE_DETAIL,
                                arguments = listOf(navArgument("moveId") { type = NavType.StringType })
                            ) { entry ->
                                val moveId = entry.arguments?.getString("moveId").orEmpty()
                                val move by viewModel.observeMove(moveId).collectAsStateWithLifecycle(initialValue = null)
                                MoveDetailScreen(
                                    move = move,
                                    activeSoreAreas = profile.soreAreas,
                                    onBack = { navController.popBackStack() },
                                    onUpdateGoalStatus = { id, status -> viewModel.updateMoveGoalStatus(id, status) },
                                    onRecordReps = { id, att, land -> viewModel.recordMoveAccuracyReps(id, att, land) },
                                    onPracticeInFormChecker = { cat, mvName ->
                                        formCategory = cat
                                        formMove = mvName
                                        formPlanInitialTab = 0
                                        navController.navigate(ROUTE_FORM_PLAN) {
                                            launchSingleTop = true
                                        }
                                    }
                                )
                            }

                            composable(ROUTE_LAB) {
                                LabScreen(
                                    allMoves = allMoves,
                                    savedCombos = combos,
                                    activeSoreAreas = profile.soreAreas,
                                    comboVerifyState = comboVerifyState,
                                    timerState = timerState,
                                    onVerifyCombo = { name, mode, steps, notes ->
                                        viewModel.verifyComboWithGemini(name, mode, steps, notes)
                                    },
                                    onSaveCombo = { name, mode, steps, notes, res ->
                                        viewModel.saveCustomCombo(name, mode, steps, notes, res)
                                    },
                                    onDeleteCombo = { viewModel.deleteCombo(it) },
                                    onConfigureTimer = { label, work, rest, rounds, steps ->
                                        viewModel.configureTimer(label, work, rest, rounds, steps, autoStart = true)
                                    },
                                    onStartTimer = { viewModel.startTimer() },
                                    onPauseTimer = { viewModel.pauseTimer() },
                                    onResetTimer = { viewModel.resetTimer() },
                                    onToggleVoice = { viewModel.toggleTimerVoice() },
                                    onLogConditioning = { name, min ->
                                        viewModel.logTrainingSession(
                                            sessionType = "Conditioning",
                                            durationMinutes = min,
                                            rpe = 8,
                                            countAsGymVisit = false,
                                            movesSummary = name,
                                            notes = "Logged from Athletic Conditioning Lab"
                                        )
                                    }
                                )
                            }

                            composable(ROUTE_FORM_PLAN) {
                                FormAndPlanScreen(
                                    initialTab = formPlanInitialTab,
                                    initialFormCategory = formCategory,
                                    initialFormMove = formMove,
                                    profile = profile,
                                    generatedPlan = generatedGameplan,
                                    aiPlanNotesState = aiGameplanNotesState,
                                    savedPlans = gameplans,
                                    onToggleLowPowerCamera = { viewModel.setLowPowerCamera(it) },
                                    onGeneratePlan = { viewModel.generateOfflineGameplan(it) },
                                    onEnhancePlanWithGemini = { viewModel.enhanceGameplanWithGemini() },
                                    onSavePlan = { viewModel.saveGeneratedGameplan() },
                                    onDeletePlan = { viewModel.deleteGameplan(it) }
                                )
                            }

                            composable(ROUTE_COACH) {
                                CoachAndSyncScreen(
                                    initialTab = coachInitialTab,
                                    profile = profile,
                                    currentUser = currentUser,
                                    pendingSyncCount = pendingSyncCount,
                                    syncState = syncState,
                                    allMoves = allMoves,
                                    attemptedMoves = attemptedMoves,
                                    logs = logs,
                                    insightsState = coachInsightsState,
                                    chatMessages = coachMessages,
                                    isChatStreaming = isChatStreaming,
                                    onLogSession = { st, dur, rpe, visit, mvSum, notes, mvId, att, land ->
                                        viewModel.logTrainingSession(st, dur, rpe, visit, mvSum, notes, mvId, att, land)
                                    },
                                    onGenerateInsights = { viewModel.generatePersonalizedInsights() },
                                    onSendChat = { viewModel.sendCoachChatMessage(it) },
                                    onGoogleSignIn = triggerGoogleSignIn,
                                    onSignOut = {
                                        AuthManager.signOut(
                                            context = context,
                                            scope = scope,
                                            onSignOutComplete = { viewModel.showBanner("Signed out. Local data preserved.") }
                                        )
                                    },
                                    onSyncNow = { viewModel.syncWithCloud() },
                                    onUpdateProfile = { n, st, h, r -> viewModel.updateAthleteProfile(n, st, h, r) },
                                    onToggleMaterialYou = { viewModel.setDynamicMaterialYou(it) },
                                    onSaveGeminiApiKey = { viewModel.saveCustomGeminiApiKey(it) },
                                    onExportJsonRequested = { exportJsonLauncher.launch("matlab_mma_backup.json") },
                                    onExportCsvRequested = { exportCsvLauncher.launch("matlab_mma_logs.csv") },
                                    onImportJsonRequested = { importJsonLauncher.launch(arrayOf("application/json", "text/plain")) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
