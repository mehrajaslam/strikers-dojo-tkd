package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SportsMartialArts
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsMartialArts
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.BeltExamCatalog
import com.example.data.BeltProgram
import com.example.data.BeltPromotionExam
import com.example.data.BeltRoadmapBuilder
import com.example.data.CustomRoutine
import com.example.data.CustomRoutineTemplates
import com.example.data.DayPlan
import com.example.data.ExerciseDefinition
import com.example.data.LocalDojoStore
import com.example.data.PoomsaePattern
import com.example.data.TaekwondoCatalog
import com.example.data.UiState
import com.example.data.progressDocId
import com.example.ui.DojoViewModel
import com.example.ui.ai.configureAppCheck
import com.example.ui.export.DojoPdfExporter
import com.example.ui.export.DojoPdfReportData
import com.example.ui.screens.BeltExamHubScreen
import com.example.ui.screens.BeltExamSimulatorScreen
import com.example.ui.screens.BeltPlanScreen
import com.example.ui.screens.BeltRoadmapScreen
import com.example.ui.screens.BodyTargetMapScreen
import com.example.ui.screens.CustomRoutineBuilderScreen
import com.example.ui.screens.CustomRoutinesHubScreen
import com.example.ui.screens.DayWorkoutScreen
import com.example.ui.screens.DojoAnalyticsScreen
import com.example.ui.screens.DojoErrorCard
import com.example.ui.screens.ExercisePlayerScreen
import com.example.ui.screens.ExercisesLibraryScreen
import com.example.ui.screens.PoomsaePracticeScreen
import com.example.ui.screens.PoomsaeScreen
import com.example.ui.screens.PremiumSheet
import com.example.ui.screens.ProgramsScreen
import com.example.ui.screens.ProgressScreen
import com.example.ui.screens.ReactionDrillScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShareableWorkoutSummary
import com.example.ui.screens.SparringTacticsScreen
import com.example.ui.screens.SparringTimerScreen
import com.example.ui.screens.StrikePowerMeterScreen
import com.example.ui.screens.TerminologyDeckScreen
import com.example.ui.theme.StrikersDojoTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Configure Firebase App Check with launch intent before Compose UI or ViewModels.
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            StrikersDojoTheme {
                DojoApp()
            }
        }
    }
}

private enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String,
) {
    PROGRAMS("Programs", Icons.Rounded.SportsMartialArts, Icons.Outlined.SportsMartialArts, "nav_programs"),
    POOMSAE("Poomsae", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_poomsae"),
    EXERCISES("Exercises", Icons.Rounded.FitnessCenter, Icons.Outlined.FitnessCenter, "nav_exercises"),
    PROGRESS("Progress", Icons.Rounded.BarChart, Icons.Outlined.BarChart, "nav_progress"),
    SETTINGS("Settings", Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings"),
}

private sealed interface DojoRoute {
    data object RootTabs : DojoRoute
    data class BeltPlanRoute(val belt: BeltProgram) : DojoRoute
    data class DayWorkoutRoute(val belt: BeltProgram, val dayPlan: DayPlan) : DojoRoute
    data class PoomsaePracticeRoute(val pattern: PoomsaePattern) : DojoRoute
    data object BeltExamHubRoute : DojoRoute
    data object BeltRoadmapRoute : DojoRoute
    data object SparringTimerRoute : DojoRoute
    data class SparringTacticsRoute(val returnTo: DojoRoute = DojoRoute.RootTabs) : DojoRoute
    data class BodyTargetMapRoute(val returnTo: DojoRoute = DojoRoute.RootTabs) : DojoRoute
    data class StrikePowerMeterRoute(val returnTo: DojoRoute = DojoRoute.RootTabs) : DojoRoute
    data object ReactionDrillRoute : DojoRoute
    data object DojoAnalyticsRoute : DojoRoute
    data object TerminologyDeckRoute : DojoRoute
    data object CustomRoutinesHubRoute : DojoRoute
    data class CustomRoutineBuilderRoute(val initialRoutine: CustomRoutine?) : DojoRoute
    data class BeltExamSimulatorRoute(val exam: BeltPromotionExam) : DojoRoute
    data class PlayerRoute(
        val titlePrefix: String,
        val beltId: String,
        val beltColorHex: Long,
        val dayNumber: Int?,
        val exercises: List<ExerciseDefinition>,
        val startIndex: Int,
        val returnTo: DojoRoute,
        val customSessionName: String? = null,
    ) : DojoRoute
}

@Composable
private fun DojoApp() {
    val scope = rememberCoroutineScope()

    val viewModel: DojoViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                DojoViewModel(localStore = LocalDojoStore(app))
            }
        },
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val progressState by viewModel.dayProgressMapState.collectAsStateWithLifecycle()
    val logsState by viewModel.workoutLogsState.collectAsStateWithLifecycle()
    val examResults by viewModel.examResultsState.collectAsStateWithLifecycle()
    val customRoutines by viewModel.customRoutinesState.collectAsStateWithLifecycle()
    val advancedStats by viewModel.advancedStatsState.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.statusBanner.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(bannerMessage) {
        bannerMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearBanner()
        }
    }

    var activeTab by remember { mutableStateOf(MainTab.PROGRAMS) }
    var currentRoute by remember { mutableStateOf<DojoRoute>(DojoRoute.RootTabs) }
    var showPremiumSheet by remember { mutableStateOf(false) }

    val profile = (profileState as? UiState.Success)?.data
    val progressMap = (progressState as? UiState.Success)?.data ?: emptyMap()
    val workoutLogs = (logsState as? UiState.Success)?.data ?: emptyList()

    val context = LocalContext.current
    val voiceCoachEnabled = profile?.voiceCoachEnabled ?: true
    val soundCuesEnabled = profile?.soundCuesEnabled ?: true
    val hapticsEnabled = profile?.hapticsEnabled ?: true

    fun launchPdfExport(featuredSummary: ShareableWorkoutSummary? = null) {
        val activeBelt = TaekwondoCatalog.beltById(profile?.activeBeltId ?: "black")
        val roadmap = BeltRoadmapBuilder.build(
            activeBeltId = activeBelt.id,
            progressMap = progressMap,
            examResults = examResults,
            workoutLogs = workoutLogs,
        )
        val report = DojoPdfReportData.fromState(
            profile = profile,
            activeBeltName = activeBelt.name,
            activeBeltColorHex = activeBelt.beltColorHex,
            roadmapSummary = roadmap,
            workoutLogs = workoutLogs,
            featuredSummary = featuredSummary,
        )
        coroutineLaunchShowSnackbar(
            scope = scope,
            host = snackbarHostState,
            message = "Generating PDF report…",
        )
        scope.launch {
            DojoPdfExporter.generateAndShareReport(context = context, report = report)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 700.dp
        val showChrome = currentRoute is DojoRoute.RootTabs

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (showChrome && !useNavRail) {
                    NavigationBar(windowInsets = WindowInsets.navigationBars) {
                        MainTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.tag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showChrome && useNavRail) {
                    NavigationRail(
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.tag),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (val route = currentRoute) {
                        is DojoRoute.RootTabs -> {
                            when {
                                profileState is UiState.Error -> {
                                    Box(
                                        modifier = Modifier.fillMaxSize().padding(24.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        DojoErrorCard(message = (profileState as UiState.Error).message)
                                    }
                                }
                                profileState is UiState.Loading && progressState is UiState.Loading -> {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                else -> {
                                    when (activeTab) {
                                        MainTab.PROGRAMS -> ProgramsScreen(
                                            profile = profile,
                                            progressMap = progressMap,
                                            examResults = examResults,
                                            workoutLogs = workoutLogs,
                                            advancedStats = advancedStats,
                                            onSelectBelt = { belt ->
                                                viewModel.selectActiveBelt(belt)
                                                currentRoute = DojoRoute.BeltPlanRoute(belt)
                                            },
                                            onResumeBeltDay = { beltId, dayNum ->
                                                val belt = TaekwondoCatalog.beltById(beltId)
                                                val day = TaekwondoCatalog.buildDayPlan(beltId, dayNum)
                                                currentRoute = DojoRoute.DayWorkoutRoute(belt, day)
                                            },
                                            onOpenPoomsae = { pattern ->
                                                activeTab = MainTab.POOMSAE
                                                currentRoute = DojoRoute.PoomsaePracticeRoute(pattern)
                                            },
                                            onOpenExamHub = {
                                                currentRoute = DojoRoute.BeltExamHubRoute
                                            },
                                            onOpenRoadmap = {
                                                currentRoute = DojoRoute.BeltRoadmapRoute
                                            },
                                            onOpenSparring = {
                                                currentRoute = DojoRoute.SparringTimerRoute
                                            },
                                            onOpenReflex = {
                                                currentRoute = DojoRoute.ReactionDrillRoute
                                            },
                                            onOpenAnalytics = {
                                                currentRoute = DojoRoute.DojoAnalyticsRoute
                                            },
                                            onOpenTerminology = {
                                                currentRoute = DojoRoute.TerminologyDeckRoute
                                            },
                                            onOpenAiTactics = {
                                                currentRoute = DojoRoute.SparringTacticsRoute(returnTo = DojoRoute.RootTabs)
                                            },
                                            onOpenTargetMap = {
                                                currentRoute = DojoRoute.BodyTargetMapRoute(returnTo = DojoRoute.RootTabs)
                                            },
                                            onOpenStrikeMeter = {
                                                currentRoute = DojoRoute.StrikePowerMeterRoute(returnTo = DojoRoute.RootTabs)
                                            },
                                            onOpenPremium = { showPremiumSheet = true },
                                        )

                                        MainTab.POOMSAE -> PoomsaeScreen(
                                            onSelectPattern = { pattern ->
                                                currentRoute = DojoRoute.PoomsaePracticeRoute(pattern)
                                            },
                                            voiceCoachEnabled = voiceCoachEnabled,
                                            soundCuesEnabled = soundCuesEnabled,
                                            hapticsEnabled = hapticsEnabled,
                                        )

                                        MainTab.EXERCISES -> ExercisesLibraryScreen(
                                            onOpenExercise = { exercise ->
                                                currentRoute = DojoRoute.PlayerRoute(
                                                    titlePrefix = exercise.category.label,
                                                    beltId = profile?.activeBeltId ?: "black",
                                                    beltColorHex = 0xFF0F172A,
                                                    dayNumber = null,
                                                    exercises = listOf(exercise),
                                                    startIndex = 0,
                                                    returnTo = DojoRoute.RootTabs,
                                                )
                                            },
                                            savedRoutinesCount = customRoutines.size,
                                            onOpenRoutinesHub = {
                                                currentRoute = DojoRoute.CustomRoutinesHubRoute
                                            },
                                            onCreateRoutine = {
                                                currentRoute = DojoRoute.CustomRoutineBuilderRoute(initialRoutine = null)
                                            },
                                        )

                                        MainTab.PROGRESS -> ProgressScreen(
                                            profile = profile,
                                            progressMap = progressMap,
                                            workoutLogs = workoutLogs,
                                            examResults = examResults,
                                            advancedStats = advancedStats,
                                            onResumeActive = { beltId, dayNum ->
                                                val belt = TaekwondoCatalog.beltById(beltId)
                                                val day = TaekwondoCatalog.buildDayPlan(beltId, dayNum)
                                                currentRoute = DojoRoute.DayWorkoutRoute(belt, day)
                                            },
                                            onOpenRoadmap = {
                                                currentRoute = DojoRoute.BeltRoadmapRoute
                                            },
                                            onOpenAnalytics = {
                                                currentRoute = DojoRoute.DojoAnalyticsRoute
                                            },
                                            onOpenBeltPlan = { belt ->
                                                viewModel.selectActiveBelt(belt)
                                                currentRoute = DojoRoute.BeltPlanRoute(belt)
                                            },
                                            onOpenPoomsae = { pattern ->
                                                activeTab = MainTab.POOMSAE
                                                currentRoute = DojoRoute.PoomsaePracticeRoute(pattern)
                                            },
                                            onOpenBeltExam = { beltId ->
                                                currentRoute = DojoRoute.BeltExamSimulatorRoute(
                                                    BeltExamCatalog.examForBelt(beltId)
                                                )
                                            },
                                            onExportPdf = { featured ->
                                                launchPdfExport(featured)
                                            },
                                        )

                                        MainTab.SETTINGS -> SettingsScreen(
                                            profile = profile,
                                            onSavePreferences = { name, goal, voice, sound, haptics ->
                                                viewModel.updatePreferences(name, goal, voice, sound, haptics)
                                            },
                                            onOpenPremium = { showPremiumSheet = true },
                                        )
                                    }
                                }
                            }
                        }

                        is DojoRoute.BeltPlanRoute -> BeltPlanScreen(
                            belt = route.belt,
                            progressMap = progressMap,
                            examResult = examResults[route.belt.id],
                            onBack = { currentRoute = DojoRoute.RootTabs },
                            onSelectDay = { dayPlan ->
                                currentRoute = DojoRoute.DayWorkoutRoute(route.belt, dayPlan)
                            },
                            onOpenBeltExam = {
                                currentRoute = DojoRoute.BeltExamSimulatorRoute(
                                    BeltExamCatalog.examForBelt(route.belt.id)
                                )
                            },
                            onLockedDayTapped = { dayNum ->
                                coroutineLaunchShowSnackbar(
                                    scope = scope,
                                    host = snackbarHostState,
                                    message = "Complete Day ${dayNum - 1} to 100% to unlock Day $dayNum.",
                                )
                            },
                        )

                        is DojoRoute.BeltExamHubRoute -> BeltExamHubScreen(
                            activeBeltId = profile?.activeBeltId ?: "black",
                            examResults = examResults,
                            onBack = { currentRoute = DojoRoute.RootTabs },
                            onStartExam = { exam ->
                                currentRoute = DojoRoute.BeltExamSimulatorRoute(exam)
                            },
                        )

                        is DojoRoute.BeltRoadmapRoute -> BeltRoadmapScreen(
                            profile = profile,
                            progressMap = progressMap,
                            examResults = examResults,
                            workoutLogs = workoutLogs,
                            onBack = { currentRoute = DojoRoute.RootTabs },
                            onOpenBeltPlan = { belt ->
                                viewModel.selectActiveBelt(belt)
                                currentRoute = DojoRoute.BeltPlanRoute(belt)
                            },
                            onOpenPoomsae = { pattern ->
                                activeTab = MainTab.POOMSAE
                                currentRoute = DojoRoute.PoomsaePracticeRoute(pattern)
                            },
                            onOpenBeltExam = { beltId ->
                                currentRoute = DojoRoute.BeltExamSimulatorRoute(
                                    BeltExamCatalog.examForBelt(beltId)
                                )
                            },
                            onExportPdf = { launchPdfExport(null) },
                        )

                        is DojoRoute.SparringTimerRoute -> SparringTimerScreen(
                            soundCuesEnabled = soundCuesEnabled,
                            voiceCoachEnabled = voiceCoachEnabled,
                            hapticsEnabled = hapticsEnabled,
                            onBack = { currentRoute = DojoRoute.RootTabs },
                            onSaveMatch = { title, durationSec, roundsDone, totalPts ->
                                viewModel.logSparringSession(
                                    beltId = profile?.activeBeltId ?: "black",
                                    summaryTitle = title,
                                    durationSeconds = durationSec,
                                    roundsCompleted = roundsDone,
                                    totalPointsScored = totalPts,
                                )
                            },
                            onOpenAiTactics = {
                                currentRoute = DojoRoute.SparringTacticsRoute(returnTo = DojoRoute.SparringTimerRoute)
                            },
                            onOpenStrikeMeter = {
                                currentRoute = DojoRoute.StrikePowerMeterRoute(returnTo = DojoRoute.SparringTimerRoute)
                            },
                        )

                        is DojoRoute.SparringTacticsRoute -> SparringTacticsScreen(
                            activeBeltName = TaekwondoCatalog.beltById(profile?.activeBeltId ?: "black").name,
                            voiceCoachEnabled = voiceCoachEnabled,
                            onBack = { currentRoute = route.returnTo },
                            onOpenTargetMap = {
                                currentRoute = DojoRoute.BodyTargetMapRoute(returnTo = route)
                            },
                        )

                        is DojoRoute.BodyTargetMapRoute -> BodyTargetMapScreen(
                            onBack = { currentRoute = route.returnTo },
                            onPracticeExercise = { exercise ->
                                currentRoute = DojoRoute.PlayerRoute(
                                    titlePrefix = "Target Drill",
                                    beltId = profile?.activeBeltId ?: "black",
                                    beltColorHex = TaekwondoCatalog.beltById(profile?.activeBeltId ?: "black").beltColorHex,
                                    dayNumber = null,
                                    exercises = listOf(exercise),
                                    startIndex = 0,
                                    returnTo = route,
                                )
                            },
                        )

                        is DojoRoute.StrikePowerMeterRoute -> StrikePowerMeterScreen(
                            advancedStats = advancedStats,
                            soundCuesEnabled = soundCuesEnabled,
                            voiceCoachEnabled = voiceCoachEnabled,
                            hapticsEnabled = hapticsEnabled,
                            onBack = { currentRoute = route.returnTo },
                            onSaveDrill = { mountLabel, durationSec, totalStrikes, peakG, peakSpeedKmh, peakScore ->
                                viewModel.recordStrikePowerDrill(
                                    beltId = profile?.activeBeltId ?: "black",
                                    mountLabel = mountLabel,
                                    durationSeconds = durationSec,
                                    totalStrikes = totalStrikes,
                                    peakG = peakG,
                                    peakSpeedKmh = peakSpeedKmh,
                                    peakPowerScore = peakScore,
                                )
                            },
                        )

                        is DojoRoute.ReactionDrillRoute -> ReactionDrillScreen(
                            advancedStats = advancedStats,
                            voiceCoachEnabled = voiceCoachEnabled,
                            soundCuesEnabled = soundCuesEnabled,
                            hapticsEnabled = hapticsEnabled,
                            onBack = { currentRoute = DojoRoute.RootTabs },
                            onCompleteDrill = { modeLabel, durationSec, hits, bestMs, bestCombo ->
                                viewModel.recordReactionDrill(
                                    beltId = profile?.activeBeltId ?: "black",
                                    modeLabel = modeLabel,
                                    durationSeconds = durationSec,
                                    hitsCompleted = hits,
                                    bestReactionMs = bestMs,
                                    bestCombo = bestCombo,
                                )
                            },
                        )

                        is DojoRoute.DojoAnalyticsRoute -> DojoAnalyticsScreen(
                            profile = profile,
                            progressMap = progressMap,
                            workoutLogs = workoutLogs,
                            examResults = examResults,
                            advancedStats = advancedStats,
                            onBack = { currentRoute = DojoRoute.RootTabs },
                            onExportPdf = { launchPdfExport(null) },
                        )

                        is DojoRoute.TerminologyDeckRoute -> TerminologyDeckScreen(
                            masteredTermIds = advancedStats.masteredTermIds,
                            voiceCoachEnabled = voiceCoachEnabled,
                            onToggleMastered = { termId ->
                                viewModel.toggleMasteredTerm(termId)
                            },
                            onBack = { currentRoute = DojoRoute.RootTabs },
                        )

                        is DojoRoute.CustomRoutinesHubRoute -> CustomRoutinesHubScreen(
                            routines = customRoutines,
                            onBack = { currentRoute = DojoRoute.RootTabs },
                            onCreateNew = {
                                currentRoute = DojoRoute.CustomRoutineBuilderRoute(initialRoutine = null)
                            },
                            onEditRoutine = { routine ->
                                currentRoute = DojoRoute.CustomRoutineBuilderRoute(initialRoutine = routine)
                            },
                            onStartRoutine = { routine ->
                                val activeBelt = TaekwondoCatalog.beltById(profile?.activeBeltId ?: "black")
                                currentRoute = DojoRoute.PlayerRoute(
                                    titlePrefix = routine.name,
                                    beltId = activeBelt.id,
                                    beltColorHex = activeBelt.beltColorHex,
                                    dayNumber = null,
                                    exercises = routine.toExerciseDefinitions(),
                                    startIndex = 0,
                                    returnTo = DojoRoute.CustomRoutinesHubRoute,
                                    customSessionName = "${routine.name} (Custom)",
                                )
                            },
                            onUseTemplate = { template ->
                                currentRoute = DojoRoute.CustomRoutineBuilderRoute(
                                    initialRoutine = CustomRoutineTemplates.cloneAsCustom(template)
                                )
                            },
                            onDeleteRoutine = { routine ->
                                viewModel.deleteCustomRoutine(routine)
                            },
                        )

                        is DojoRoute.CustomRoutineBuilderRoute -> CustomRoutineBuilderScreen(
                            initialRoutine = route.initialRoutine,
                            onBack = { currentRoute = DojoRoute.CustomRoutinesHubRoute },
                            onSaveRoutine = { routine ->
                                viewModel.saveCustomRoutine(routine)
                                currentRoute = DojoRoute.CustomRoutinesHubRoute
                            },
                            onSaveAndStart = { routine ->
                                viewModel.saveCustomRoutine(routine)
                                val activeBelt = TaekwondoCatalog.beltById(profile?.activeBeltId ?: "black")
                                currentRoute = DojoRoute.PlayerRoute(
                                    titlePrefix = routine.name,
                                    beltId = activeBelt.id,
                                    beltColorHex = activeBelt.beltColorHex,
                                    dayNumber = null,
                                    exercises = routine.toExerciseDefinitions(),
                                    startIndex = 0,
                                    returnTo = DojoRoute.CustomRoutinesHubRoute,
                                    customSessionName = "${routine.name} (Custom)",
                                )
                            },
                        )

                        is DojoRoute.BeltExamSimulatorRoute -> BeltExamSimulatorScreen(
                            exam = route.exam,
                            athleteName = profile?.displayName ?: "Dojo Athlete",
                            soundCuesEnabled = soundCuesEnabled,
                            onBack = { currentRoute = DojoRoute.BeltExamHubRoute },
                            onSubmitResult = { result ->
                                viewModel.submitPromotionExam(
                                    result = result,
                                    beltName = route.exam.beltName,
                                    targetBeltName = route.exam.targetBeltName,
                                    techniqueCount = route.exam.techniques.size,
                                    promoteActiveBelt = result.passed && route.exam.targetBeltId != route.exam.beltId,
                                )
                            },
                            onOpenTargetBelt = { targetBeltId ->
                                val targetBelt = TaekwondoCatalog.beltById(targetBeltId)
                                viewModel.selectActiveBelt(targetBelt)
                                currentRoute = DojoRoute.BeltPlanRoute(targetBelt)
                            },
                        )

                        is DojoRoute.DayWorkoutRoute -> DayWorkoutScreen(
                            belt = route.belt,
                            dayPlan = route.dayPlan,
                            progressDoc = progressMap[progressDocId(route.belt.id, route.dayPlan.dayNumber)],
                            onBack = { currentRoute = DojoRoute.BeltPlanRoute(route.belt) },
                            onStartFromIndex = { startIdx ->
                                currentRoute = DojoRoute.PlayerRoute(
                                    titlePrefix = route.dayPlan.title,
                                    beltId = route.belt.id,
                                    beltColorHex = route.belt.beltColorHex,
                                    dayNumber = route.dayPlan.dayNumber,
                                    exercises = route.dayPlan.exercises,
                                    startIndex = startIdx,
                                    returnTo = route,
                                )
                            },
                            onResetDay = {
                                viewModel.resetDay(route.belt.id, route.dayPlan.dayNumber)
                            },
                        )

                        is DojoRoute.PoomsaePracticeRoute -> PoomsaePracticeScreen(
                            pattern = route.pattern,
                            athleteName = profile?.displayName ?: "Dojo Athlete",
                            streakDays = (profile?.streakDays ?: 0L).toInt(),
                            voiceCoachEnabled = voiceCoachEnabled,
                            soundCuesEnabled = soundCuesEnabled,
                            hapticsEnabled = hapticsEnabled,
                            onBack = { currentRoute = DojoRoute.RootTabs },
                            onCompletePattern = { patternTitle, beltId, moveCount, durationSec ->
                                viewModel.logSingleTechnique(
                                    beltId = beltId,
                                    exerciseName = "$patternTitle Poomsae",
                                    durationSeconds = durationSec,
                                    repsCompleted = moveCount,
                                )
                            },
                        )

                        is DojoRoute.PlayerRoute -> ExercisePlayerScreen(
                            titlePrefix = route.titlePrefix,
                            beltId = route.beltId,
                            beltColorHex = route.beltColorHex,
                            exercises = route.exercises,
                            startIndex = route.startIndex,
                            athleteName = profile?.displayName ?: "Dojo Athlete",
                            streakDays = (profile?.streakDays ?: 0L).toInt(),
                            voiceCoachEnabled = voiceCoachEnabled,
                            soundCuesEnabled = soundCuesEnabled,
                            hapticsEnabled = hapticsEnabled,
                            isSingleTechnique = route.dayNumber == null && route.exercises.size <= 1,
                            onBack = { currentRoute = route.returnTo },
                            onProgressChanged = { completedCount, elapsedSeconds, lastIndex ->
                                route.dayNumber?.let { dayNum ->
                                    viewModel.saveExerciseProgress(
                                        beltId = route.beltId,
                                        dayNumber = dayNum,
                                        completedCount = completedCount,
                                        totalExercises = route.exercises.size,
                                        elapsedSeconds = elapsedSeconds,
                                        lastExerciseIndex = lastIndex,
                                    )
                                }
                            },
                            onSessionFinished = { elapsedSeconds, totalReps, lastName ->
                                val dayNum = route.dayNumber
                                if (dayNum != null) {
                                    viewModel.completeDaySession(
                                        beltId = route.beltId,
                                        dayNumber = dayNum,
                                        totalExercises = route.exercises.size,
                                        elapsedSeconds = elapsedSeconds,
                                        repsCompleted = totalReps,
                                    )
                                } else {
                                    viewModel.logSingleTechnique(
                                        beltId = route.beltId,
                                        exerciseName = route.customSessionName ?: lastName,
                                        durationSeconds = elapsedSeconds,
                                        repsCompleted = totalReps,
                                    )
                                }
                            },
                            onExportWorkoutPdf = { summary ->
                                launchPdfExport(summary)
                            },
                        )
                    }
                }
            }
        }
    }

    if (showPremiumSheet) {
        PremiumSheet(onDismiss = { showPremiumSheet = false })
    }
}

private fun coroutineLaunchShowSnackbar(
    scope: CoroutineScope,
    host: SnackbarHostState,
    message: String,
) {
    scope.launch {
        host.currentSnackbarData?.dismiss()
        host.showSnackbar(message)
    }
}
