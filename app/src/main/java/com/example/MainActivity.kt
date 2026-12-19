package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.GoatStrings
import com.example.core.configureAppCheck
import com.example.domain.RightsDeclaration
import com.example.domain.StudioDestination
import com.example.domain.TrackType
import com.example.ui.StudioViewModel
import com.example.ui.components.StudioStatusStrip
import com.example.core.AppLanguage
import com.example.ui.screens.AboutOpenSourceScreen
import com.example.ui.screens.AiProviderManagerScreen
import com.example.ui.screens.AudioToolsScreen
import com.example.ui.screens.BeatAnalyzerScreen
import com.example.ui.screens.BootSplashScreen
import com.example.ui.screens.ExportAndBackupScreen
import com.example.ui.screens.ExternalReferencesScreen
import com.example.ui.screens.FxPresetLibraryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InstrumentsAndEqScreen
import com.example.ui.screens.ModelHubScreen
import com.example.ui.screens.ModelLabScreen
import com.example.ui.screens.MultitrackDawScreen
import com.example.ui.screens.NewProjectScreen
import com.example.ui.screens.ProjectsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StyleTemplatesScreen
import com.example.ui.screens.VocalStudioScreen
import com.example.ui.theme.GoatStudioTheme
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioHairline
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioRack
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent BEFORE any UI/ViewModel/AI calls
        configureAppCheck(this, intent)

        // STEP 2: Enable full edge-to-edge layout
        enableEdgeToEdge()

        setContent {
            GoatStudioTheme {
                GoatStudioApp()
            }
        }
    }
}

private data class NavItemSpec(
    val dest: StudioDestination,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private fun labelFor(dest: StudioDestination, s: GoatStrings): String = when (dest) {
    StudioDestination.HOME -> s.navHome
    StudioDestination.NEW_PROJECT -> s.navNewProject
    StudioDestination.PROJECTS -> s.navProjects
    StudioDestination.AI_MODELS -> s.navAiModels
    StudioDestination.VOCAL_STUDIO -> s.navVocalStudio
    StudioDestination.ANALYZER -> s.navBeatAnalyzer
    StudioDestination.MODEL_LAB -> s.navModelLab
    StudioDestination.DAW -> s.navDaw
    StudioDestination.INSTRUMENTS -> s.navInstruments
    StudioDestination.AUDIO_TOOLS -> s.navAudioTools
    StudioDestination.STYLE_TEMPLATES -> s.navStyleTemplates
    StudioDestination.FX_PRESETS -> s.navFxPresets
    StudioDestination.MODEL_HUB -> s.navModelHub
    StudioDestination.EXTERNAL_REFS -> s.navExternalRefs
    StudioDestination.EXPORT_BACKUP -> s.navExport
    StudioDestination.SETTINGS -> s.navSettings
    StudioDestination.ABOUT -> s.navAbout
}

private val ALL_NAV_GROUPS = listOf(
    "MAIN" to listOf(
        NavItemSpec(StudioDestination.HOME, Icons.Rounded.Home, Icons.Outlined.Home),
        NavItemSpec(StudioDestination.NEW_PROJECT, Icons.Rounded.CreateNewFolder, Icons.Outlined.CreateNewFolder),
        NavItemSpec(StudioDestination.PROJECTS, Icons.Rounded.FolderOpen, Icons.Outlined.FolderOpen),
    ),
    "AI STUDIO" to listOf(
        NavItemSpec(StudioDestination.AI_MODELS, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
        NavItemSpec(StudioDestination.MODEL_HUB, Icons.Rounded.Memory, Icons.Outlined.Memory),
        NavItemSpec(StudioDestination.STYLE_TEMPLATES, Icons.Rounded.Style, Icons.Outlined.Style),
        NavItemSpec(StudioDestination.VOCAL_STUDIO, Icons.Rounded.Mic, Icons.Outlined.Mic),
        NavItemSpec(StudioDestination.ANALYZER, Icons.Rounded.GraphicEq, Icons.Outlined.GraphicEq),
        NavItemSpec(StudioDestination.MODEL_LAB, Icons.Rounded.Science, Icons.Outlined.Science),
    ),
    "DAW" to listOf(
        NavItemSpec(StudioDestination.DAW, Icons.Rounded.Tune, Icons.Outlined.Tune),
        NavItemSpec(StudioDestination.FX_PRESETS, Icons.Rounded.AutoFixHigh, Icons.Outlined.AutoFixHigh),
        NavItemSpec(StudioDestination.INSTRUMENTS, Icons.Rounded.Equalizer, Icons.Outlined.Equalizer),
    ),
    "TOOLS" to listOf(
        NavItemSpec(StudioDestination.AUDIO_TOOLS, Icons.Rounded.Build, Icons.Outlined.Build),
        NavItemSpec(StudioDestination.EXTERNAL_REFS, Icons.Rounded.Link, Icons.Outlined.Link),
        NavItemSpec(StudioDestination.EXPORT_BACKUP, Icons.Rounded.Download, Icons.Outlined.Download),
    ),
    "SETTINGS" to listOf(
        NavItemSpec(StudioDestination.SETTINGS, Icons.Rounded.Settings, Icons.Outlined.Settings),
        NavItemSpec(StudioDestination.ABOUT, Icons.Rounded.Code, Icons.Outlined.Code),
    ),
)

private val FLAT_RAIL_ITEMS = listOf(
    NavItemSpec(StudioDestination.HOME, Icons.Rounded.Home, Icons.Outlined.Home),
    NavItemSpec(StudioDestination.AI_MODELS, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    NavItemSpec(StudioDestination.VOCAL_STUDIO, Icons.Rounded.Mic, Icons.Outlined.Mic),
    NavItemSpec(StudioDestination.DAW, Icons.Rounded.Tune, Icons.Outlined.Tune),
    NavItemSpec(StudioDestination.INSTRUMENTS, Icons.Rounded.Equalizer, Icons.Outlined.Equalizer),
    NavItemSpec(StudioDestination.AUDIO_TOOLS, Icons.Rounded.Build, Icons.Outlined.Build),
    NavItemSpec(StudioDestination.EXPORT_BACKUP, Icons.Rounded.Download, Icons.Outlined.Download),
    NavItemSpec(StudioDestination.SETTINGS, Icons.Rounded.Settings, Icons.Outlined.Settings),
)

private val BOTTOM_NAV_ITEMS = listOf(
    NavItemSpec(StudioDestination.HOME, Icons.Rounded.Home, Icons.Outlined.Home),
    NavItemSpec(StudioDestination.AI_MODELS, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    NavItemSpec(StudioDestination.DAW, Icons.Rounded.Tune, Icons.Outlined.Tune),
    NavItemSpec(StudioDestination.AUDIO_TOOLS, Icons.Rounded.Build, Icons.Outlined.Build),
    NavItemSpec(StudioDestination.PROJECTS, Icons.Rounded.FolderOpen, Icons.Outlined.FolderOpen),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoatStudioApp(vm: StudioViewModel = viewModel()) {
    val strings by vm.strings.collectAsStateWithLifecycle()
    var showSplash by rememberSaveable { mutableStateOf(true) }

    if (showSplash) {
        BootSplashScreen(
            quote = vm.launchQuote,
            strings = strings,
            onFinished = { showSplash = false },
        )
        return
    }

    val destination by vm.currentDestination.collectAsStateWithLifecycle()
    val status by vm.status.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val providerStatuses by vm.providerStatuses.collectAsStateWithLifecycle()
    val engineJobs by vm.engineJobs.collectAsStateWithLifecycle()
    val pendingApproval by vm.pendingPaidApproval.collectAsStateWithLifecycle()
    val projects by vm.projects.collectAsStateWithLifecycle()
    val activeProject by vm.activeProject.collectAsStateWithLifecycle()
    val activeTracks by vm.activeTracks.collectAsStateWithLifecycle()
    val activeClips by vm.activeClips.collectAsStateWithLifecycle()
    val selectedClipId by vm.selectedClipId.collectAsStateWithLifecycle()
    val beatReport by vm.latestBeatReport.collectAsStateWithLifecycle()
    val alignmentReport by vm.latestAlignmentReport.collectAsStateWithLifecycle()
    val aiMixState by vm.aiMixInsightState.collectAsStateWithLifecycle()
    val aiVocalState by vm.aiVocalBlueprintState.collectAsStateWithLifecycle()
    val aiModelAdviceState by vm.aiModelAdviceState.collectAsStateWithLifecycle()
    val isPlaying by vm.isPlaying.collectAsStateWithLifecycle()
    val playheadMs by vm.playheadMs.collectAsStateWithLifecycle()
    val totalDurationMs by vm.totalDurationMs.collectAsStateWithLifecycle()
    val meterLevels by vm.meterLevels.collectAsStateWithLifecycle()
    val canUndo by vm.canUndo.collectAsStateWithLifecycle()
    val canRedo by vm.canRedo.collectAsStateWithLifecycle()
    val isRecording by vm.isRecordingVocal.collectAsStateWithLifecycle()
    val recLevel by vm.recordingLevel.collectAsStateWithLifecycle()
    val recElapsedMs by vm.recordingElapsedMs.collectAsStateWithLifecycle()
    val modelVersions by vm.modelVersions.collectAsStateWithLifecycle()
    val evalLogs by vm.evaluationLogs.collectAsStateWithLifecycle()
    val exportHistory by vm.exportHistory.collectAsStateWithLifecycle()
    val lastExport by vm.lastExportResult.collectAsStateWithLifecycle()
    val lastBackupExport by vm.lastBackupExport.collectAsStateWithLifecycle()
    val lastBackupImport by vm.lastBackupImport.collectAsStateWithLifecycle()
    val lastStems by vm.lastStemsResult.collectAsStateWithLifecycle()
    val convertedResults by vm.convertedResults.collectAsStateWithLifecycle()
    val benchRunning by vm.benchmarkRunning.collectAsStateWithLifecycle()
    val benchDelta by vm.lastBenchmarkDelta.collectAsStateWithLifecycle()
    // V4.2 state flows
    val midiNotes by vm.activeMidiNotes.collectAsStateWithLifecycle()
    val automationPoints by vm.activeAutomationPoints.collectAsStateWithLifecycle()
    val metronomeEnabled by vm.metronomeEnabled.collectAsStateWithLifecycle()
    val customFxPresets by vm.customFxPresets.collectAsStateWithLifecycle()
    val activeFxPresetId by vm.selectedFxPresetId.collectAsStateWithLifecycle()
    val localModels by vm.localModels.collectAsStateWithLifecycle()
    val externalRefs by vm.externalReferences.collectAsStateWithLifecycle()

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val quickBeatPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            vm.importBeatFromUri(uri, RightsDeclaration.OWN_ORIGINAL)
            vm.navigate(StudioDestination.ANALYZER)
        }
    }

    // Paid API Cost Confirmation Gate
    pendingApproval?.let { approval ->
        AlertDialog(
            onDismissRequest = vm::dismissPaidApproval,
            title = { Text(strings.pmCostConfirmTitle) },
            text = {
                Text("${approval.provider.label} — ${approval.actionTitle}\n\n${strings.pmCostConfirmBody}\n(${approval.costNote})")
            },
            confirmButton = {
                Button(
                    onClick = vm::confirmPaidApproval,
                    colors = ButtonDefaults.buttonColors(containerColor = StudioAmber, contentColor = StudioObsidian),
                ) {
                    Text(strings.approveAndRun, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = vm::dismissPaidApproval) { Text(strings.cancel) }
            },
        )
    }

    if (destination != StudioDestination.HOME) {
        BackHandler {
            vm.navigate(StudioDestination.HOME)
        }
    }

    val vocalTrackIds = activeTracks.filter {
        it.trackType != TrackType.BEAT.name &&
            it.trackType != TrackType.BASS.name &&
            it.trackType != TrackType.SYNTH.name &&
            it.trackType != TrackType.DRUMS.name
    }.map { it.id }.toSet()
    val vocalClips = activeClips.filter { it.trackId in vocalTrackIds }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 840.dp

        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = !useRail,
            drawerContent = {
                ModalDrawerSheet(
                    drawerContainerColor = StudioRack,
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                ) {
                    Row(
                        modifier = Modifier.padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_goat_studio_fg),
                            contentDescription = "GOAT Studio emblem",
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(10.dp)),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("GOAT STUDIO V4.2", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(strings.engineBadge, style = MaterialTheme.typography.labelSmall, color = StudioAmber)
                        }
                    }
                    HorizontalDivider(color = StudioHairline)
                    Spacer(Modifier.height(6.dp))
                    ALL_NAV_GROUPS.forEach { (groupKey, items) ->
                        val groupLabel = when (groupKey) {
                            "AI STUDIO" -> strings.grpAiStudio
                            "DAW" -> strings.grpDaw
                            "TOOLS" -> strings.grpAudioTools
                            "SETTINGS" -> strings.grpSettings
                            else -> "GOAT"
                        }
                        if (groupKey != "MAIN") {
                            Text(
                                text = groupLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioAmber,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                            )
                        }
                        items.forEach { item ->
                            val lbl = labelFor(item.dest, strings)
                            NavigationDrawerItem(
                                selected = destination == item.dest,
                                onClick = {
                                    scope.launch { drawerState.close() }
                                    vm.navigate(item.dest)
                                },
                                label = { Text(lbl, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                icon = {
                                    Icon(
                                        imageVector = if (destination == item.dest) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = lbl,
                                    )
                                },
                                colors = NavigationDrawerItemDefaults.colors(
                                    selectedContainerColor = StudioAmber.copy(alpha = 0.16f),
                                    selectedIconColor = StudioAmber,
                                    selectedTextColor = StudioAmber,
                                ),
                                modifier = Modifier
                                    .padding(horizontal = 12.dp, vertical = 1.dp)
                                    .testTag("drawer_${item.dest.route}"),
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }
            },
        ) {
            Scaffold(
                containerColor = StudioObsidian,
                contentWindowInsets = WindowInsets.safeDrawing,
                topBar = {
                    CenterAlignedTopAppBar(
                        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                            containerColor = StudioObsidian,
                            titleContentColor = MaterialTheme.colorScheme.onBackground,
                        ),
                        navigationIcon = {
                            if (!useRail) {
                                IconButton(
                                    onClick = { scope.launch { drawerState.open() } },
                                    modifier = Modifier.testTag("open_drawer_button"),
                                ) {
                                    Icon(Icons.Outlined.Menu, contentDescription = "Open studio menu")
                                }
                            }
                        },
                        title = {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = if (destination == StudioDestination.HOME) "GOAT STUDIO" else labelFor(destination, strings),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                activeProject?.let {
                                    if (destination != StudioDestination.HOME) {
                                        Text(
                                            text = "${it.name} • ${"%.0f".format(it.bpm)} BPM ${it.musicalKey}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = StudioAmber,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { vm.navigate(StudioDestination.SETTINGS) },
                                modifier = Modifier.testTag("topbar_settings_button"),
                            ) {
                                Icon(
                                    imageVector = if (destination == StudioDestination.SETTINGS) Icons.Rounded.Settings else Icons.Outlined.Settings,
                                    contentDescription = strings.navSettings,
                                )
                            }
                        },
                    )
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = StudioRack,
                            tonalElevation = 0.dp,
                        ) {
                            BOTTOM_NAV_ITEMS.forEach { item ->
                                val selected = destination == item.dest
                                val lbl = labelFor(item.dest, strings)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { vm.navigate(item.dest) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = lbl,
                                        )
                                    },
                                    label = { Text(lbl.substringBefore(" "), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = StudioObsidian,
                                        selectedTextColor = StudioAmber,
                                        indicatorColor = StudioAmber,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                                    modifier = Modifier.testTag("nav_${item.dest.route}"),
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = StudioRack,
                            modifier = Modifier.fillMaxHeight(),
                        ) {
                            FLAT_RAIL_ITEMS.forEach { item ->
                                val selected = destination == item.dest
                                val lbl = labelFor(item.dest, strings)
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { vm.navigate(item.dest) },
                                    icon = {
                                        Icon(
                                            if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = lbl,
                                        )
                                    },
                                    label = { Text(lbl.substringBefore(" "), maxLines = 1) },
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        StudioStatusStrip(
                            isBusy = status.isBusy,
                            busyMessage = status.busyMessage,
                            toastMessage = status.toastMessage,
                            errorMessage = status.errorMessage,
                            onDismiss = vm::clearMessages,
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .then(
                                    if (destination != StudioDestination.DAW) {
                                        Modifier.widthIn(max = 720.dp)
                                    } else {
                                        Modifier
                                    }
                                ),
                        ) {
                            Crossfade(targetState = destination, label = "screen_crossfade") { screen ->
                                when (screen) {
                                    StudioDestination.HOME -> HomeScreen(
                                        strings = strings,
                                        activeProject = activeProject,
                                        recentProjects = projects,
                                        activeProviderLabel = settings.activeProvider.label,
                                        onNavigate = vm::navigate,
                                        onOpenProject = { vm.openProject(it, StudioDestination.DAW) },
                                        onImportBeatClick = { quickBeatPicker.launch(arrayOf("audio/*", "application/ogg")) },
                                        onLoadReferenceSession = vm::loadPlayableReferenceSession,
                                    )
                                    StudioDestination.NEW_PROJECT -> NewProjectScreen(
                                        onCreateProject = vm::createProject,
                                    )
                                    StudioDestination.PROJECTS -> ProjectsScreen(
                                        strings = strings,
                                        projects = projects,
                                        activeProjectId = activeProject?.id,
                                        exports = exportHistory,
                                        onOpenProject = vm::openProject,
                                        onRenameProject = vm::renameProject,
                                        onDuplicateProject = vm::duplicateProject,
                                        onDeleteProject = vm::deleteProject,
                                        onNewProject = { vm.navigate(StudioDestination.NEW_PROJECT) },
                                        onBuildShareIntent = vm::buildShareIntent,
                                    )
                                    StudioDestination.AI_MODELS -> AiProviderManagerScreen(
                                        settings = settings,
                                        strings = strings,
                                        statuses = providerStatuses,
                                        deviceReport = vm.deviceCompatibility,
                                        jobs = engineJobs,
                                        onSaveSettings = vm::updateSettings,
                                        onDisconnect = vm::disconnectProvider,
                                        onRefreshStatuses = vm::refreshProviderStatuses,
                                        onCancelJob = vm::cancelEngineJob,
                                        onClearJobs = vm::clearEngineJobs,
                                    )
                                    StudioDestination.VOCAL_STUDIO -> VocalStudioScreen(
                                        activeProject = activeProject,
                                        vocalClips = vocalClips,
                                        alignmentReport = alignmentReport,
                                        aiBlueprintState = aiVocalState,
                                        activeProvider = settings.activeProvider,
                                        isRecording = isRecording,
                                        recordingLevel = recLevel,
                                        recordingElapsedMs = recElapsedMs,
                                        onStartRecord = vm::startVocalRecording,
                                        onStopRecord = vm::stopVocalRecording,
                                        onImportVocal = vm::importVocalFromUri,
                                        onRunAutoAlign = vm::runAutomaticVocalAlignment,
                                        onRestoreOriginal = vm::restoreOriginalVocal,
                                        onCreateDoubleTrack = vm::createDoubleTrackLayer,
                                        onGenerateBlueprint = vm::generateVocalBlueprint,
                                        onNavigate = vm::navigate,
                                    )
                                    StudioDestination.ANALYZER -> BeatAnalyzerScreen(
                                        beatReport = beatReport,
                                        aiInsightState = aiMixState,
                                        activeProviderLabel = settings.activeProvider.label,
                                        onImportBeat = vm::importBeatFromUri,
                                        onLoadReferenceSession = vm::loadPlayableReferenceSession,
                                        onRequestAiInsight = vm::requestAiMixAnalysis,
                                        onNavigate = vm::navigate,
                                    )
                                    StudioDestination.MODEL_LAB -> ModelLabScreen(
                                        versions = modelVersions,
                                        logs = evalLogs,
                                        benchmarkRunning = benchRunning,
                                        lastBenchmarkDelta = benchDelta,
                                        aiAdviceState = aiModelAdviceState,
                                        onRunBenchmark = vm::runModelLabBenchmark,
                                        onActivateVersion = vm::activateModelVersion,
                                        onRequestAdvice = vm::requestModelLabAdvice,
                                        onClearLogs = vm::clearEvaluationLogs,
                                    )
                                    StudioDestination.DAW -> MultitrackDawScreen(
                                        project = activeProject,
                                        tracks = activeTracks,
                                        clips = activeClips,
                                        selectedClipId = selectedClipId,
                                        isPlaying = isPlaying,
                                        playheadMs = playheadMs,
                                        totalDurationMs = totalDurationMs,
                                        meterLevels = meterLevels,
                                        canUndo = canUndo,
                                        canRedo = canRedo,
                                        lastExportResult = lastExport,
                                        onTogglePlayback = vm::togglePlayback,
                                        onSeek = vm::seekPlayhead,
                                        onSetLooping = vm::setLooping,
                                        onUndo = vm::undo,
                                        onRedo = vm::redo,
                                        onSelectClip = vm::selectClip,
                                        onUpdateTrack = vm::updateTrack,
                                        onUpdateClip = vm::updateClip,
                                        onUpdateProjectMaster = vm::updateProjectMaster,
                                        onSplitClip = vm::splitSelectedClipAtPlayhead,
                                        onDuplicateClip = vm::duplicateSelectedClip,
                                        onDeleteClip = vm::deleteSelectedClip,
                                        onNudgeClip = vm::nudgeSelectedClip,
                                        onRestoreOriginal = vm::restoreOriginalVocal,
                                        onAddTrack = vm::addEmptyTrack,
                                        onAddMarker = vm::addProjectMarker,
                                        onExport = { f, t, sr, br -> vm.exportCurrentProject(f, t, sr, br) },
                                        onBuildShareIntent = vm::buildShareIntent,
                                        onLoadReferenceSession = vm::loadPlayableReferenceSession,
                                        isTr = settings.language == AppLanguage.TR,
                                        midiNotes = midiNotes,
                                        automationPoints = automationPoints,
                                        metronomeEnabled = metronomeEnabled,
                                        onStopPlayback = vm::stopPlayback,
                                        onRewind = vm::rewindPlayback,
                                        onToggleMetronome = vm::toggleMetronome,
                                        onUpdateBpm = vm::updateProjectBpm,
                                        onToggleMidiNote = vm::toggleMidiNote,
                                        onClearTrackMidi = vm::clearMidiForTrack,
                                        onTriggerKey = vm::triggerPianoKey,
                                        onTriggerDrum = vm::triggerDrumPad,
                                        onAddAutomationPoint = vm::addAutomationPoint,
                                        onClearAutomation = vm::clearAutomation,
                                        onApplyFxPreset = vm::applyFxPresetToTrack,
                                        onOpenFxLibrary = { vm.navigate(StudioDestination.FX_PRESETS) },
                                    )
                                    StudioDestination.INSTRUMENTS -> InstrumentsAndEqScreen(
                                        strings = strings,
                                        tracks = activeTracks,
                                        onPreviewSynth = vm::previewSynth,
                                        onRenderSynthToTrack = vm::renderSynthToTrack,
                                        onApplyFxToTrack = vm::applyFxToTrack,
                                    )
                                    StudioDestination.AUDIO_TOOLS -> AudioToolsScreen(
                                        strings = strings,
                                        hasActiveProject = activeProject != null,
                                        lastStems = lastStems,
                                        convertedResults = convertedResults,
                                        onSeparateFromUri = vm::separateAudioFromUri,
                                        onSeparateActiveBeat = vm::separateActiveBeat,
                                        onAddStemToDaw = vm::addStemFileToDaw,
                                        onBatchConvert = vm::batchConvertUris,
                                        onBuildShareIntent = vm::buildShareIntent,
                                        onPreviewStemFile = vm::previewAudioFile,
                                    )
                                    StudioDestination.STYLE_TEMPLATES -> StyleTemplatesScreen(
                                        strings = strings,
                                        activeProjectName = activeProject?.name,
                                        onApplyTemplate = vm::applyStyleTemplate,
                                    )
                                    StudioDestination.FX_PRESETS -> FxPresetLibraryScreen(
                                        strings = strings,
                                        tracks = activeTracks,
                                        customPresets = customFxPresets,
                                        activePresetId = activeFxPresetId,
                                        onApplyPreset = vm::applyFxPresetToTrack,
                                        onSaveCustomPreset = vm::saveCustomFxPreset,
                                        onDeleteCustomPreset = vm::deleteCustomFxPreset,
                                    )
                                    StudioDestination.MODEL_HUB -> ModelHubScreen(
                                        strings = strings,
                                        models = localModels,
                                        deviceReport = vm.deviceCompatibility,
                                        availableStorageBytes = vm.availableStorageBytes(),
                                        onImportModelFile = vm::importLocalModelWeights,
                                        onVerifyModel = vm::verifyInstalledModel,
                                        onRemoveModel = vm::removeLocalModelFile,
                                        onShowMessage = vm::showToast,
                                    )
                                    StudioDestination.EXTERNAL_REFS -> ExternalReferencesScreen(
                                        strings = strings,
                                        references = externalRefs,
                                        onAddReference = vm::addExternalReference,
                                        onDeleteReference = vm::deleteExternalReference,
                                        onImportAuthorizedLocalAudio = { uri ->
                                            vm.importBeatFromUri(uri, RightsDeclaration.OWN_ORIGINAL)
                                            vm.navigate(StudioDestination.DAW)
                                        },
                                    )
                                    StudioDestination.EXPORT_BACKUP -> ExportAndBackupScreen(
                                        strings = strings,
                                        activeProject = activeProject,
                                        tracks = activeTracks,
                                        exports = exportHistory,
                                        lastExport = lastExport,
                                        lastBackupExport = lastBackupExport,
                                        lastBackupImport = lastBackupImport,
                                        onExport = vm::exportCurrentProject,
                                        onExportZip = vm::exportFullProjectZip,
                                        onImportZip = vm::importFullProjectZip,
                                        onBuildShareIntent = vm::buildShareIntent,
                                    )
                                    StudioDestination.SETTINGS -> SettingsScreen(
                                        settings = settings,
                                        strings = strings,
                                        onSetLanguage = vm::setLanguage,
                                        onSaveSettings = vm::updateSettings,
                                        onNavigate = vm::navigate,
                                    )
                                    StudioDestination.ABOUT -> AboutOpenSourceScreen(
                                        strings = strings,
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
