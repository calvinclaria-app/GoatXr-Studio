package com.example.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AceMusicProvider
import com.example.ai.AudioEngineV3Registry
import com.example.ai.CustomExternalAdapter
import com.example.ai.DeviceCompatibilityReport
import com.example.ai.GeminiAiLogicProvider
import com.example.ai.LocalDspInsightProvider
import com.example.ai.ModelHubManager
import com.example.ai.MusicAiProvider
import com.example.ai.OpenAiCompatibleProvider
import com.example.ai.ProviderCredentials
import com.example.audio.AudioDecoder
import com.example.audio.AudioExporter
import com.example.audio.AudioToolsEngine
import com.example.audio.BeatVocalAnalyzer
import com.example.audio.ConvertedAudioResult
import com.example.audio.DawSnapshot
import com.example.audio.DrumAndKeyboardSynth
import com.example.audio.DrumPadKind
import com.example.audio.MultitrackEngine
import com.example.audio.SeparatedStemsResult
import com.example.audio.StudioDemoGenerator
import com.example.audio.SynthInstrument
import com.example.audio.SynthParams
import com.example.audio.UndoRedoManager
import com.example.audio.VocalAlignmentEngine
import com.example.audio.VocalRecorder
import com.example.audio.WavCodec
import com.example.core.AppLanguage
import com.example.core.GoatLocalization
import com.example.core.GoatStrings
import com.example.core.MalboraKazimQuotes
import com.example.data.BackupExportResult
import com.example.data.BackupImportResult
import com.example.data.ProjectBackupManager
import com.example.data.local.AnalysisEntity
import com.example.data.local.AutomationPointEntity
import com.example.data.local.ClipEntity
import com.example.data.local.CustomFxPresetEntity
import com.example.data.local.EvaluationLogEntity
import com.example.data.local.ExportHistoryEntity
import com.example.data.local.ExternalReferenceEntity
import com.example.data.local.GoatDatabase
import com.example.data.local.LocalModelEntity
import com.example.data.local.MidiNoteEntity
import com.example.data.local.ModelVersionEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.TrackEntity
import com.example.domain.AiMixInsight
import com.example.domain.AiProviderType
import com.example.domain.AiTaskState
import com.example.domain.AlignmentReport
import com.example.domain.AudioAnalysisReport
import com.example.domain.CostTier
import com.example.domain.EngineJobRecord
import com.example.domain.ExportFormat
import com.example.domain.ExportResult
import com.example.domain.ExportTarget
import com.example.domain.FxPresetLibrary
import com.example.domain.MeterLevels
import com.example.domain.NormalizationMode
import com.example.domain.ProviderStatusInfo
import com.example.domain.RightsDeclaration
import com.example.domain.SongSection
import com.example.domain.StudioDestination
import com.example.domain.StyleTemplate
import com.example.domain.TrackFxSettings
import com.example.domain.TrackType
import com.example.domain.VocalBlueprint
import com.example.domain.VocalDeliveryStyle
import com.example.domain.VocalVoiceMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

private const val TAG = "StudioViewModel"
private const val PREFS_NAME = "goat_studio_prefs"

data class StudioSettings(
    val activeProvider: AiProviderType = AiProviderType.GEMINI_AI_LOGIC,
    val language: AppLanguage = AppLanguage.TR,
    val openAiApiKey: String = "",
    val openAiModel: String = "gpt-4o-mini",
    val sunoMcpToken: String = "",
    val aceMusicApiKey: String = "",
    val aceMusicEndpoint: String = "https://api.acemusic.ai/v1/generate",
    val externalModelBEndpoint: String = "",
    val externalModelBApiKey: String = "",
    val externalModelBName: String = "custom-music-v1",
    val defaultSampleRate: Int = 44100,
    val consentErrorTelemetry: Boolean = false,
    val consentFeedbackEvaluation: Boolean = false,
    val preserveOriginalBackups: Boolean = true,
    val regionCountryCode: String = ModelHubManager.detectDeviceCountryFallback(),
) {
    fun toCredentials(): ProviderCredentials = ProviderCredentials(
        openAiApiKey = openAiApiKey,
        openAiModel = openAiModel,
        sunoMcpToken = sunoMcpToken,
        aceMusicApiKey = aceMusicApiKey,
        aceMusicEndpoint = aceMusicEndpoint,
        externalModelBEndpoint = externalModelBEndpoint,
        externalModelBApiKey = externalModelBApiKey,
        externalModelBName = externalModelBName,
    )
}

data class PendingPaidApproval(
    val provider: AiProviderType,
    val actionTitle: String,
    val costNote: String,
    val onApprove: () -> Unit,
)

data class StudioStatus(
    val isBusy: Boolean = false,
    val busyMessage: String = "",
    val toastMessage: String? = null,
    val errorMessage: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class StudioViewModel(application: Application) : AndroidViewModel(application) {
    private val context: Context = application.applicationContext
    private val dao = GoatDatabase.getInstance(context).goatDao()
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val audioDir: File get() = File(context.filesDir, "audio_store").apply { mkdirs() }

    private val decoder = AudioDecoder(context)
    val engine = MultitrackEngine()
    val recorder = VocalRecorder()
    private val exporter = AudioExporter(context, engine)
    private val backupManager = ProjectBackupManager(context, dao)
    private val undoRedo = UndoRedoManager()

    private val geminiProvider = GeminiAiLogicProvider()
    private val localProvider = LocalDspInsightProvider()
    private val activeJobHandles = mutableMapOf<String, Job>()

    // Session-stable Malbora Kazım launch quote (never re-randomizes on rotation)
    val launchQuote: String = MalboraKazimQuotes.nextLaunchQuote(context)

    val deviceCompatibility: DeviceCompatibilityReport =
        AudioEngineV3Registry.checkDeviceCompatibility(context)

    private val _currentDestination = MutableStateFlow(StudioDestination.HOME)
    val currentDestination: StateFlow<StudioDestination> = _currentDestination.asStateFlow()

    private val _activeProjectId = MutableStateFlow<Long?>(null)
    val activeProjectId: StateFlow<Long?> = _activeProjectId.asStateFlow()

    private val _selectedClipId = MutableStateFlow<Long?>(null)
    val selectedClipId: StateFlow<Long?> = _selectedClipId.asStateFlow()

    private val _selectedTrackId = MutableStateFlow<Long?>(null)
    val selectedTrackId: StateFlow<Long?> = _selectedTrackId.asStateFlow()

    private val _status = MutableStateFlow(StudioStatus())
    val status: StateFlow<StudioStatus> = _status.asStateFlow()

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<StudioSettings> = _settings.asStateFlow()

    private val _strings = MutableStateFlow(GoatLocalization.forLanguage(_settings.value.language))
    val strings: StateFlow<GoatStrings> = _strings.asStateFlow()

    private val _providerStatuses = MutableStateFlow(
        AudioEngineV3Registry.evaluateStatuses(context, _settings.value.toCredentials())
    )
    val providerStatuses: StateFlow<List<ProviderStatusInfo>> = _providerStatuses.asStateFlow()

    private val _engineJobs = MutableStateFlow<List<EngineJobRecord>>(emptyList())
    val engineJobs: StateFlow<List<EngineJobRecord>> = _engineJobs.asStateFlow()

    private val _pendingPaidApproval = MutableStateFlow<PendingPaidApproval?>(null)
    val pendingPaidApproval: StateFlow<PendingPaidApproval?> = _pendingPaidApproval.asStateFlow()

    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()

    private val _canRedo = MutableStateFlow(false)
    val canRedo: StateFlow<Boolean> = _canRedo.asStateFlow()

    private val _latestBeatReport = MutableStateFlow<AudioAnalysisReport?>(null)
    val latestBeatReport: StateFlow<AudioAnalysisReport?> = _latestBeatReport.asStateFlow()

    private val _latestVocalReport = MutableStateFlow<AudioAnalysisReport?>(null)
    val latestVocalReport: StateFlow<AudioAnalysisReport?> = _latestVocalReport.asStateFlow()

    private val _latestAlignmentReport = MutableStateFlow<AlignmentReport?>(null)
    val latestAlignmentReport: StateFlow<AlignmentReport?> = _latestAlignmentReport.asStateFlow()

    private val _aiMixInsightState = MutableStateFlow<AiTaskState<AiMixInsight>>(AiTaskState.Idle)
    val aiMixInsightState: StateFlow<AiTaskState<AiMixInsight>> = _aiMixInsightState.asStateFlow()

    private val _aiVocalBlueprintState = MutableStateFlow<AiTaskState<VocalBlueprint>>(AiTaskState.Idle)
    val aiVocalBlueprintState: StateFlow<AiTaskState<VocalBlueprint>> = _aiVocalBlueprintState.asStateFlow()

    private val _aiModelAdviceState = MutableStateFlow<AiTaskState<String>>(AiTaskState.Idle)
    val aiModelAdviceState: StateFlow<AiTaskState<String>> = _aiModelAdviceState.asStateFlow()

    private val _lastExportResult = MutableStateFlow<ExportResult?>(null)
    val lastExportResult: StateFlow<ExportResult?> = _lastExportResult.asStateFlow()

    private val _lastBackupExport = MutableStateFlow<BackupExportResult?>(null)
    val lastBackupExport: StateFlow<BackupExportResult?> = _lastBackupExport.asStateFlow()

    private val _lastBackupImport = MutableStateFlow<BackupImportResult?>(null)
    val lastBackupImport: StateFlow<BackupImportResult?> = _lastBackupImport.asStateFlow()

    private val _lastStemsResult = MutableStateFlow<SeparatedStemsResult?>(null)
    val lastStemsResult: StateFlow<SeparatedStemsResult?> = _lastStemsResult.asStateFlow()

    private val _convertedResults = MutableStateFlow<List<ConvertedAudioResult>>(emptyList())
    val convertedResults: StateFlow<List<ConvertedAudioResult>> = _convertedResults.asStateFlow()

    private val _benchmarkRunning = MutableStateFlow(false)
    val benchmarkRunning: StateFlow<Boolean> = _benchmarkRunning.asStateFlow()

    private val _lastBenchmarkDelta = MutableStateFlow<Pair<Float, Float>?>(null)
    val lastBenchmarkDelta: StateFlow<Pair<Float, Float>?> = _lastBenchmarkDelta.asStateFlow()

    val isPlaying: StateFlow<Boolean> = engine.isPlaying
    val playheadMs: StateFlow<Long> = engine.playheadMs
    val totalDurationMs: StateFlow<Long> = engine.totalDurationMs
    val meterLevels: StateFlow<MeterLevels> = engine.meterLevels
    val isRecordingVocal: StateFlow<Boolean> = recorder.isRecording
    val recordingLevel: StateFlow<Float> = recorder.inputLevel
    val recordingElapsedMs: StateFlow<Long> = recorder.elapsedMs

    val projects: StateFlow<List<ProjectEntity>> = dao.observeProjects()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeProject: StateFlow<ProjectEntity?> = _activeProjectId
        .flatMapLatest { id -> if (id == null) flowOf(null) else dao.observeProjectById(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activeTracks: StateFlow<List<TrackEntity>> = _activeProjectId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else dao.observeTracks(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeClips: StateFlow<List<ClipEntity>> = _activeProjectId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else dao.observeClipsForProject(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeAnalyses: StateFlow<List<AnalysisEntity>> = _activeProjectId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else dao.observeAnalyses(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val modelVersions: StateFlow<List<ModelVersionEntity>> = dao.observeModelVersions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val evaluationLogs: StateFlow<List<EvaluationLogEntity>> = dao.observeEvaluationLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val exportHistory: StateFlow<List<ExportHistoryEntity>> = dao.observeExportHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // V4.2 StateFlows
    val metronomeEnabled: StateFlow<Boolean> = engine.metronomeEnabled

    val activeMidiNotes: StateFlow<List<MidiNoteEntity>> = _activeProjectId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else dao.observeMidiNotesForProject(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeAutomationPoints: StateFlow<List<AutomationPointEntity>> = _activeProjectId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else dao.observeAutomationForProject(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customFxPresets: StateFlow<List<CustomFxPresetEntity>> = dao.observeCustomFxPresets()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val localModels: StateFlow<List<LocalModelEntity>> = dao.observeLocalModels()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val externalReferences: StateFlow<List<ExternalReferenceEntity>> = dao.observeExternalReferences()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedFxPresetId = MutableStateFlow("fx_pop_vocal_clean")
    val selectedFxPresetId: StateFlow<String> = _selectedFxPresetId.asStateFlow()

    init {
        viewModelScope.launch {
            seedModelVersionsIfEmpty()
            dao.upsertLocalModels(ModelHubManager.defaultCatalog)
            // Restore last opened project ID if still exists
            val savedId = prefs.getLong("last_project_id", -1L)
            if (savedId > 0 && dao.getProjectById(savedId) != null) {
                _activeProjectId.value = savedId
            }
        }
        // Automatically keep latest analysis report in memory when project analyses update
        viewModelScope.launch {
            combine(activeAnalyses, _latestBeatReport) { list, current -> list to current }.collect { (list, current) ->
                if (current == null) {
                    val beat = list.firstOrNull { it.sourceKind == "BEAT" }
                    if (beat != null) _latestBeatReport.value = beat.toDomainReport()
                }
            }
        }
    }

    private suspend fun seedModelVersionsIfEmpty() {
        if (dao.getActiveModelVersion() != null) return
        val now = System.currentTimeMillis()
        dao.insertModelVersions(
            listOf(
                ModelVersionEntity(
                    versionId = "goat-align-1.2",
                    displayName = "GOAT-Align v1.2 (WSOLA-lite)",
                    engineType = "DSP_ALIGNER",
                    avgAlignmentErrorMs = 0f,
                    bpmAccuracyPct = 96.4f,
                    isActive = true,
                    isRollbackTarget = false,
                    notes = "Hann-windowed overlap-add with local cross-correlation frame matching and adaptive half/double tempo check. Run Benchmark to measure live ms error.",
                    validatedAtMs = now,
                ),
                ModelVersionEntity(
                    versionId = "goat-align-1.1",
                    displayName = "GOAT-Align v1.1 (Shift-Only)",
                    engineType = "DSP_ALIGNER",
                    avgAlignmentErrorMs = 0f,
                    bpmAccuracyPct = 92.8f,
                    isActive = false,
                    isRollbackTarget = true,
                    notes = "Stable rollback baseline using pure onset phase alignment without time-stretch warping.",
                    validatedAtMs = now - 86_400_000L * 7,
                ),
            )
        )
    }

    private fun loadSettings(): StudioSettings {
        val providerName = prefs.getString("ai_provider", AiProviderType.GEMINI_AI_LOGIC.name)
        val provider = runCatching { AiProviderType.valueOf(providerName ?: "") }
            .getOrDefault(AiProviderType.GEMINI_AI_LOGIC)
        val langCode = prefs.getString("app_language", AppLanguage.TR.code)
        val lang = AppLanguage.entries.firstOrNull { it.code == langCode } ?: AppLanguage.TR
        return StudioSettings(
            activeProvider = provider,
            language = lang,
            openAiApiKey = prefs.getString("openai_key", "").orEmpty(),
            openAiModel = prefs.getString("openai_model", "gpt-4o-mini").orEmpty().ifBlank { "gpt-4o-mini" },
            sunoMcpToken = prefs.getString("suno_mcp_token", "").orEmpty(),
            aceMusicApiKey = prefs.getString("ace_music_key", "").orEmpty(),
            aceMusicEndpoint = prefs.getString("ace_music_endpoint", "https://api.acemusic.ai/v1/generate").orEmpty()
                .ifBlank { "https://api.acemusic.ai/v1/generate" },
            externalModelBEndpoint = prefs.getString("model_b_endpoint", "").orEmpty(),
            externalModelBApiKey = prefs.getString("model_b_key", "").orEmpty(),
            externalModelBName = prefs.getString("model_b_name", "custom-music-v1").orEmpty().ifBlank { "custom-music-v1" },
            defaultSampleRate = prefs.getInt("default_sr", 44100),
            consentErrorTelemetry = prefs.getBoolean("consent_error_telemetry", false),
            consentFeedbackEvaluation = prefs.getBoolean("consent_feedback_eval", false),
            preserveOriginalBackups = prefs.getBoolean("preserve_originals", true),
            regionCountryCode = prefs.getString("region_country_code", ModelHubManager.detectDeviceCountryFallback())
                ?: ModelHubManager.detectDeviceCountryFallback(),
        )
    }

    fun updateSettings(newSettings: StudioSettings) {
        _settings.value = newSettings
        _strings.value = GoatLocalization.forLanguage(newSettings.language)
        prefs.edit()
            .putString("ai_provider", newSettings.activeProvider.name)
            .putString("app_language", newSettings.language.code)
            .putString("openai_key", newSettings.openAiApiKey)
            .putString("openai_model", newSettings.openAiModel)
            .putString("suno_mcp_token", newSettings.sunoMcpToken)
            .putString("ace_music_key", newSettings.aceMusicApiKey)
            .putString("ace_music_endpoint", newSettings.aceMusicEndpoint)
            .putString("model_b_endpoint", newSettings.externalModelBEndpoint)
            .putString("model_b_key", newSettings.externalModelBApiKey)
            .putString("model_b_name", newSettings.externalModelBName)
            .putInt("default_sr", newSettings.defaultSampleRate)
            .putBoolean("consent_error_telemetry", newSettings.consentErrorTelemetry)
            .putBoolean("consent_feedback_eval", newSettings.consentFeedbackEvaluation)
            .putBoolean("preserve_originals", newSettings.preserveOriginalBackups)
            .putString("region_country_code", newSettings.regionCountryCode)
            .apply()
        refreshProviderStatuses()
        showToast(if (newSettings.language == AppLanguage.TR) "Ayarlar yerel olarak kaydedildi." else "Settings saved locally.")
    }

    fun setLanguage(language: AppLanguage) {
        updateSettings(_settings.value.copy(language = language))
    }

    fun refreshProviderStatuses() {
        _providerStatuses.value = AudioEngineV3Registry.evaluateStatuses(context, _settings.value.toCredentials())
    }

    fun disconnectProvider(type: AiProviderType) {
        val cur = _settings.value
        val updated = when (type) {
            AiProviderType.OPENAI_COMPATIBLE -> cur.copy(openAiApiKey = "")
            AiProviderType.SUNO_WORKFLOW -> cur.copy(sunoMcpToken = "")
            AiProviderType.ACE_MUSIC -> cur.copy(aceMusicApiKey = "")
            AiProviderType.EXTERNAL_MODEL_B -> cur.copy(externalModelBApiKey = "", externalModelBEndpoint = "")
            else -> cur
        }
        updateSettings(updated)
    }

    fun dismissPaidApproval() {
        _pendingPaidApproval.value = null
    }

    fun confirmPaidApproval() {
        val pending = _pendingPaidApproval.value ?: return
        _pendingPaidApproval.value = null
        pending.onApprove()
    }

    private fun runWithCostGate(actionTitle: String, block: () -> Unit) {
        val provider = _settings.value.activeProvider
        if (provider.costTier == CostTier.EXTERNAL_API_BILLING) {
            val statusInfo = _providerStatuses.value.firstOrNull { it.type == provider }
            _pendingPaidApproval.value = PendingPaidApproval(
                provider = provider,
                actionTitle = actionTitle,
                costNote = statusInfo?.estimatedCostNote ?: provider.costTier.labelEn,
                onApprove = block,
            )
        } else {
            block()
        }
    }

    private fun trackEngineJob(title: String, provider: String, block: suspend () -> String) {
        val jobId = UUID.randomUUID().toString().take(8)
        _engineJobs.update { listOf(EngineJobRecord(jobId, title, provider, "RUNNING")) + it.take(19) }
        val handle = viewModelScope.launch {
            try {
                val detail = block()
                _engineJobs.update { list ->
                    list.map { if (it.id == jobId) it.copy(status = "DONE", detail = detail) else it }
                }
            } catch (e: CancellationException) {
                _engineJobs.update { list ->
                    list.map { if (it.id == jobId) it.copy(status = "CANCELLED", detail = "Cancelled by user") else it }
                }
                throw e
            } catch (e: Exception) {
                _engineJobs.update { list ->
                    list.map { if (it.id == jobId) it.copy(status = "FAILED", detail = e.localizedMessage.orEmpty()) else it }
                }
            } finally {
                activeJobHandles.remove(jobId)
            }
        }
        activeJobHandles[jobId] = handle
    }

    fun cancelEngineJob(jobId: String) {
        activeJobHandles[jobId]?.cancel()
    }

    fun clearEngineJobs() {
        _engineJobs.update { it.filter { job -> job.status == "RUNNING" } }
    }

    private fun resolveProvider(): MusicAiProvider {
        val s = _settings.value
        val creds = s.toCredentials()
        return when (s.activeProvider) {
            AiProviderType.GEMINI_AI_LOGIC -> geminiProvider
            AiProviderType.OPENAI_COMPATIBLE -> OpenAiCompatibleProvider(s.openAiApiKey, s.openAiModel)
            AiProviderType.ACE_MUSIC -> AceMusicProvider(s.aceMusicApiKey, s.aceMusicEndpoint)
            AiProviderType.EXTERNAL_MODEL_B -> CustomExternalAdapter(creds)
            AiProviderType.SUNO_WORKFLOW -> localProvider
            AiProviderType.LOCAL_MODEL_A -> localProvider
            AiProviderType.LOCAL_DSP_ONLY -> localProvider
        }
    }

    fun navigate(destination: StudioDestination) {
        _currentDestination.value = destination
    }

    fun clearMessages() {
        _status.update { it.copy(toastMessage = null, errorMessage = null) }
    }

    fun showToast(msg: String) {
        _status.update { it.copy(toastMessage = msg, errorMessage = null) }
    }

    private fun showError(msg: String, logCategory: String? = "TECHNICAL_ERROR") {
        _status.update { it.copy(isBusy = false, busyMessage = "", errorMessage = msg) }
        if (logCategory != null && _settings.value.consentErrorTelemetry) {
            viewModelScope.launch {
                dao.insertEvaluationLog(
                    EvaluationLogEntity(
                        category = logCategory,
                        modelVersion = dao.getActiveModelVersion()?.versionId ?: "goat-align-1.2",
                        summary = msg.take(240),
                        consentedForImprovement = true,
                    )
                )
            }
        }
    }

    fun openProject(projectId: Long, goTo: StudioDestination = StudioDestination.DAW) {
        engine.stop()
        undoRedo.clear()
        syncUndoRedoFlags()
        _activeProjectId.value = projectId
        _latestBeatReport.value = null
        _latestVocalReport.value = null
        _latestAlignmentReport.value = null
        _selectedClipId.value = null
        _selectedTrackId.value = null
        prefs.edit().putLong("last_project_id", projectId).apply()
        _currentDestination.value = goTo
    }

    fun createProject(
        name: String,
        genre: String,
        bpm: Float,
        musicalKey: String,
        scale: String,
        rights: RightsDeclaration,
        beatUri: Uri? = null,
        includeReferenceAudio: Boolean = false,
    ) {
        viewModelScope.launch {
            _status.update { it.copy(isBusy = true, busyMessage = "Creating studio session...") }
            try {
                val projectId = dao.insertProject(
                    ProjectEntity(
                        name = name.ifBlank { "New GOAT Session" },
                        genre = genre.ifBlank { "Hip-Hop / R&B" },
                        bpm = bpm.coerceIn(60f, 185f),
                        musicalKey = musicalKey,
                        scale = scale,
                        sampleRate = _settings.value.defaultSampleRate,
                        rightsDeclaration = rights.name,
                    )
                )
                val beatTrackId = dao.insertTrack(
                    TrackEntity(
                        projectId = projectId,
                        name = "Instrumental",
                        trackType = TrackType.BEAT.name,
                        colorHex = 0xFFF5A623,
                        orderIndex = 0,
                        volume = 0.85f,
                    )
                )
                val leadVocalTrackId = dao.insertTrack(
                    TrackEntity(
                        projectId = projectId,
                        name = "Lead Vocal",
                        trackType = TrackType.VOCAL_LEAD.name,
                        colorHex = 0xFF00D4FF,
                        orderIndex = 1,
                        volume = 0.95f,
                        compEnabled = true,
                        reverbMix = 0.14f,
                    )
                )
                dao.insertTrack(
                    TrackEntity(
                        projectId = projectId,
                        name = "Double / Harmony",
                        trackType = TrackType.HARMONY.name,
                        colorHex = 0xFF9B7BFF,
                        orderIndex = 2,
                        volume = 0.60f,
                        pan = 0.25f,
                        reverbMix = 0.24f,
                    )
                )
                _activeProjectId.value = projectId
                prefs.edit().putLong("last_project_id", projectId).apply()

                if (beatUri != null) {
                    importBeatInternal(projectId, beatTrackId, beatUri, rights)
                } else if (includeReferenceAudio) {
                    generateReferenceSessionInternal(projectId, beatTrackId, leadVocalTrackId, bpm, musicalKey, scale)
                }

                _status.update { it.copy(isBusy = false, busyMessage = "") }
                _currentDestination.value = if (beatUri != null || includeReferenceAudio) {
                    StudioDestination.ANALYZER
                } else {
                    StudioDestination.DAW
                }
                showToast("Session '${name.ifBlank { "New GOAT Session" }}' ready.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "createProject failed", e)
                showError(e.localizedMessage ?: "Failed to create project.")
            }
        }
    }

    fun deleteProject(projectId: Long) {
        viewModelScope.launch {
            if (_activeProjectId.value == projectId) {
                engine.stop()
                _activeProjectId.value = null
            }
            dao.deleteProject(projectId)
            showToast(if (_settings.value.language == AppLanguage.TR) "Proje silindi." else "Project deleted.")
        }
    }

    fun renameProject(projectId: Long, newName: String) {
        val clean = newName.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            val proj = dao.getProjectById(projectId) ?: return@launch
            dao.updateProject(proj.copy(name = clean, updatedAtMs = System.currentTimeMillis()))
            showToast(if (_settings.value.language == AppLanguage.TR) "Proje yeniden adlandırıldı." else "Project renamed.")
        }
    }

    fun duplicateProject(projectId: Long) {
        viewModelScope.launch {
            val orig = dao.getProjectById(projectId) ?: return@launch
            val tracks = dao.getTracks(projectId)
            val clips = dao.getClipsForProject(projectId)
            val newPid = dao.insertProject(
                orig.copy(
                    id = 0,
                    name = "${orig.name} (Copy)",
                    createdAtMs = System.currentTimeMillis(),
                    updatedAtMs = System.currentTimeMillis(),
                )
            )
            val mapTrack = mutableMapOf<Long, Long>()
            for (t in tracks) {
                val nt = dao.insertTrack(t.copy(id = 0, projectId = newPid))
                mapTrack[t.id] = nt
            }
            for (c in clips) {
                val targetTid = mapTrack[c.trackId] ?: continue
                dao.insertClip(c.copy(id = 0, trackId = targetTid, createdAtMs = System.currentTimeMillis()))
            }
            showToast(if (_settings.value.language == AppLanguage.TR) "Proje çoğaltıldı." else "Project duplicated.")
        }
    }

    fun addProjectMarker(timeMs: Long, label: String) {
        viewModelScope.launch {
            val proj = activeProject.value ?: return@launch
            val safeLabel = label.replace("|", " ").replace(":", " ").trim().ifBlank { "Marker" }
            val entry = "${timeMs.coerceAtLeast(0L)}:$safeLabel"
            val nextCsv = if (proj.markersCsv.isBlank()) entry else "${proj.markersCsv}|$entry"
            dao.updateProject(proj.copy(markersCsv = nextCsv, updatedAtMs = System.currentTimeMillis()))
            showToast(if (_settings.value.language == AppLanguage.TR) "İşaretleyici eklendi: $safeLabel" else "Marker added: $safeLabel")
        }
    }

    fun loadPlayableReferenceSession() {
        createProject(
            name = "Midnight Gold (Ref)",
            genre = "Melodic Pop / R&B",
            bpm = 124f,
            musicalKey = "A",
            scale = "Minor",
            rights = RightsDeclaration.OWN_ORIGINAL,
            beatUri = null,
            includeReferenceAudio = true,
        )
    }

    private suspend fun generateReferenceSessionInternal(
        projectId: Long,
        beatTrackId: Long,
        vocalTrackId: Long,
        bpm: Float,
        musicalKey: String,
        scale: String,
    ) = withContext(Dispatchers.Default) {
        _status.update { it.copy(busyMessage = "Synthesizing reference beat & vocal guide...") }
        val sr = 44100
        val beatPcm = StudioDemoGenerator.generateInstrumentalBeat(bpm = bpm, key = musicalKey, scale = scale, bars = 8, sampleRate = sr)
        val beatFile = File(audioDir, "ref_beat_${System.currentTimeMillis()}.wav")
        WavCodec.writeWav(beatFile, beatPcm.left, beatPcm.right, sr, 16)
        val beatPeaks = WavCodec.buildWaveformPeaks(beatPcm.toMono(), 180)
        val beatAnalysis = BeatVocalAnalyzer.analyze(beatPcm, isVocal = false)

        dao.insertClip(
            ClipEntity(
                trackId = beatTrackId,
                name = "Ref Beat (${bpm.toInt()} BPM $musicalKey $scale)",
                originalFilePath = beatFile.absolutePath,
                activeFilePath = beatFile.absolutePath,
                startMs = 0L,
                sourceDurationMs = beatPcm.durationMs,
                waveformCsv = beatPeaks.joinToString(",") { "%.3f".format(it) },
            )
        )

        val vocalPcm = StudioDemoGenerator.generateMisalignedVocalGuide(
            targetBeatBpm = bpm,
            key = musicalKey,
            scale = scale,
            deliberateShiftMs = 165L,
            deliberateTempoDriftRatio = 0.96f,
            sampleRate = sr,
        )
        val vocalFile = File(audioDir, "ref_vocal_unaligned_${System.currentTimeMillis()}.wav")
        WavCodec.writeWav(vocalFile, vocalPcm.left, vocalPcm.right, sr, 16)
        val vocalPeaks = WavCodec.buildWaveformPeaks(vocalPcm.toMono(), 180)
        val vocalAnalysis = BeatVocalAnalyzer.analyze(vocalPcm, isVocal = true)

        val clipId = dao.insertClip(
            ClipEntity(
                trackId = vocalTrackId,
                name = "Vocal Guide (Unaligned Take)",
                originalFilePath = vocalFile.absolutePath,
                activeFilePath = vocalFile.absolutePath,
                startMs = 0L,
                sourceDurationMs = vocalPcm.durationMs,
                waveformCsv = vocalPeaks.joinToString(",") { "%.3f".format(it) },
            )
        )
        _selectedClipId.value = clipId

        val project = dao.getProjectById(projectId)
        if (project != null) {
            dao.updateProject(
                project.copy(
                    bpm = beatAnalysis.bpm,
                    musicalKey = beatAnalysis.musicalKey,
                    scale = beatAnalysis.scale,
                    beatFileName = beatFile.name,
                    updatedAtMs = System.currentTimeMillis(),
                )
            )
        }
        persistAnalysis(projectId, "Reference Beat (${beatPcm.durationMs / 1000}s)", "BEAT", beatAnalysis)
        persistAnalysis(projectId, "Reference Vocal Guide", "VOCAL", vocalAnalysis)
        _latestBeatReport.value = beatAnalysis
        _latestVocalReport.value = vocalAnalysis
    }

    fun importBeatFromUri(uri: Uri, rights: RightsDeclaration = RightsDeclaration.OWN_ORIGINAL) {
        viewModelScope.launch {
            val projectId = ensureActiveProject()
            val tracks = dao.getTracks(projectId)
            val beatTrack = tracks.firstOrNull { it.trackType == TrackType.BEAT.name }
                ?: dao.insertTrack(
                    TrackEntity(projectId = projectId, name = "Instrumental", trackType = TrackType.BEAT.name, colorHex = 0xFFF5A623, orderIndex = 0)
                ).let { TrackEntity(id = it, projectId = projectId, name = "Instrumental", trackType = TrackType.BEAT.name, colorHex = 0xFFF5A623) }

            _status.update { it.copy(isBusy = true, busyMessage = "Decoding & analyzing audio...") }
            try {
                importBeatInternal(projectId, beatTrack.id, uri, rights)
                _status.update { it.copy(isBusy = false, busyMessage = "") }
                showToast("Beat imported & analyzed non-destructively.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "importBeat failed", e)
                showError("Audio import failed: ${e.localizedMessage ?: "unsupported format"}")
            }
        }
    }

    private suspend fun importBeatInternal(projectId: Long, beatTrackId: Long, uri: Uri, rights: RightsDeclaration) {
        val asset = decoder.decodeFromUri(uri, _settings.value.defaultSampleRate)
        val analysis = withContext(Dispatchers.Default) { BeatVocalAnalyzer.analyze(asset.pcm, isVocal = false) }
        val clipId = dao.insertClip(
            ClipEntity(
                trackId = beatTrackId,
                name = asset.displayName,
                originalFilePath = asset.originalWavFile.absolutePath,
                activeFilePath = asset.originalWavFile.absolutePath,
                startMs = 0L,
                sourceDurationMs = asset.pcm.durationMs,
                waveformCsv = asset.waveformPeaks.joinToString(",") { "%.3f".format(it) },
            )
        )
        _selectedClipId.value = clipId
        dao.getProjectById(projectId)?.let { p ->
            dao.updateProject(
                p.copy(
                    bpm = analysis.bpm,
                    musicalKey = analysis.musicalKey,
                    scale = analysis.scale,
                    timeSignature = analysis.timeSignature,
                    rightsDeclaration = rights.name,
                    beatFileName = asset.displayName,
                    updatedAtMs = System.currentTimeMillis(),
                )
            )
        }
        persistAnalysis(projectId, asset.displayName, "BEAT", analysis)
        _latestBeatReport.value = analysis
    }

    fun importVocalFromUri(uri: Uri, targetTrackType: TrackType = TrackType.VOCAL_LEAD) {
        viewModelScope.launch {
            val projectId = ensureActiveProject()
            _status.update { it.copy(isBusy = true, busyMessage = "Decoding & analyzing vocal...") }
            try {
                val trackId = getOrCreateTrack(projectId, targetTrackType)
                val asset = decoder.decodeFromUri(uri, _settings.value.defaultSampleRate)
                val analysis = withContext(Dispatchers.Default) { BeatVocalAnalyzer.analyze(asset.pcm, isVocal = true) }
                pushUndoSnapshot("Import Vocal")
                val clipId = dao.insertClip(
                    ClipEntity(
                        trackId = trackId,
                        name = asset.displayName,
                        originalFilePath = asset.originalWavFile.absolutePath,
                        activeFilePath = asset.originalWavFile.absolutePath,
                        startMs = 0L,
                        sourceDurationMs = asset.pcm.durationMs,
                        waveformCsv = asset.waveformPeaks.joinToString(",") { "%.3f".format(it) },
                    )
                )
                _selectedClipId.value = clipId
                persistAnalysis(projectId, asset.displayName, "VOCAL", analysis)
                _latestVocalReport.value = analysis
                _status.update { it.copy(isBusy = false, busyMessage = "") }
                showToast("Vocal imported. Ready for automatic alignment.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "importVocal failed", e)
                showError("Vocal import failed: ${e.localizedMessage ?: "unsupported audio"}")
            }
        }
    }

    fun startVocalRecording() {
        if (recorder.isRecording.value) return
        viewModelScope.launch {
            val projectId = ensureActiveProject()
            val trackId = getOrCreateTrack(projectId, TrackType.VOCAL_LEAD)
            val file = File(audioDir, "rec_vocal_${System.currentTimeMillis()}.wav")
            try {
                val pcm = recorder.recordToWav(file, 44100)
                if (pcm.frameCount < 4410) {
                    showToast("Recording too short — hold at least 0.5 seconds.")
                    return@launch
                }
                _status.update { it.copy(isBusy = true, busyMessage = "Analyzing recorded vocal...") }
                val peaks = WavCodec.buildWaveformPeaks(pcm.toMono(), 180)
                val analysis = withContext(Dispatchers.Default) { BeatVocalAnalyzer.analyze(pcm, isVocal = true) }
                pushUndoSnapshot("Record Vocal")
                val clipId = dao.insertClip(
                    ClipEntity(
                        trackId = trackId,
                        name = "Vocal Take (${pcm.durationMs / 1000}s)",
                        originalFilePath = file.absolutePath,
                        activeFilePath = file.absolutePath,
                        startMs = 0L,
                        sourceDurationMs = pcm.durationMs,
                        waveformCsv = peaks.joinToString(",") { "%.3f".format(it) },
                    )
                )
                _selectedClipId.value = clipId
                persistAnalysis(projectId, "Recorded Vocal Take", "VOCAL", analysis)
                _latestVocalReport.value = analysis
                _status.update { it.copy(isBusy = false, busyMessage = "") }
                showToast("Vocal recorded non-destructively (${pcm.durationMs / 1000}s).")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Recording failed", e)
                showError("Recording error: ${e.localizedMessage ?: "microphone unavailable"}")
            }
        }
    }

    fun stopVocalRecording() {
        recorder.stop()
    }

    fun runAutomaticVocalAlignment(
        vocalClipId: Long? = null,
        targetPitchSemitones: Float = 0f,
        manualShiftOffsetMs: Long = 0L,
        preserveTempoLock: Boolean = true,
    ) {
        viewModelScope.launch {
            val projectId = _activeProjectId.value ?: run {
                showError("Open or create a project first.")
                return@launch
            }
            val tracks = dao.getTracks(projectId)
            val clips = dao.getClipsForProject(projectId)
            val beatTrackIds = tracks.filter { it.trackType == TrackType.BEAT.name }.map { it.id }.toSet()
            val beatClip = clips.firstOrNull { it.trackId in beatTrackIds }
            val vocalClip = if (vocalClipId != null) {
                clips.firstOrNull { it.id == vocalClipId }
            } else {
                clips.firstOrNull { it.id == _selectedClipId.value && it.trackId !in beatTrackIds }
                    ?: clips.firstOrNull { it.trackId !in beatTrackIds }
            }

            if (beatClip == null) {
                showError("Import or generate an instrumental beat before running alignment.")
                return@launch
            }
            if (vocalClip == null) {
                showError("Import or record a vocal track before running alignment.")
                return@launch
            }

            _status.update { it.copy(isBusy = true, busyMessage = "Aligning vocal transients to beat grid...") }
            try {
                pushUndoSnapshot("Auto Vocal Alignment")
                val outFile = File(audioDir, "aligned_${System.currentTimeMillis()}_${vocalClip.id}.wav")
                val output = withContext(Dispatchers.Default) {
                    val beatPcm = WavCodec.readWav(File(beatClip.activeFilePath))
                    // ALWAYS read from originalFilePath so repeated alignments never degrade audio!
                    val origVocalPcm = WavCodec.readWav(File(vocalClip.originalFilePath))
                    VocalAlignmentEngine.alignVocalToBeat(
                        beatPcm = beatPcm,
                        vocalPcm = origVocalPcm,
                        originalClipId = vocalClip.id,
                        outputFile = outFile,
                        targetPitchSemitones = targetPitchSemitones,
                        manualShiftOffsetMs = manualShiftOffsetMs,
                        preserveTempoLock = preserveTempoLock,
                    )
                }

                val peaks = WavCodec.buildWaveformPeaks(output.alignedPcm.toMono(), 180)
                val newStart = output.report.appliedGlobalShiftMs.coerceAtLeast(0L)
                val newTrimStart = if (output.report.appliedGlobalShiftMs < 0L) {
                    (-output.report.appliedGlobalShiftMs).coerceAtMost(output.alignedPcm.durationMs / 2)
                } else 0L

                val updated = vocalClip.copy(
                    activeFilePath = output.alignedFile.absolutePath,
                    startMs = newStart,
                    trimStartMs = newTrimStart,
                    sourceDurationMs = output.alignedPcm.durationMs,
                    pitchSemitones = targetPitchSemitones,
                    stretchRatio = output.report.appliedStretchRatio,
                    isAlignedCopy = true,
                    waveformCsv = peaks.joinToString(",") { "%.3f".format(it) },
                )
                engine.invalidateCache(vocalClip.activeFilePath)
                dao.updateClip(updated)

                val finalReport = output.report.copy(alignedVocalClipId = updated.id)
                _latestAlignmentReport.value = finalReport

                if (_settings.value.consentFeedbackEvaluation) {
                    dao.insertEvaluationLog(
                        EvaluationLogEntity(
                            category = "ALIGNMENT_BENCHMARK",
                            modelVersion = dao.getActiveModelVersion()?.versionId ?: "goat-align-1.2",
                            summary = finalReport.summary,
                            metricBeforeMs = finalReport.avgErrorBeforeMs,
                            metricAfterMs = finalReport.avgErrorAfterMs,
                            userApproved = true,
                            consentedForImprovement = true,
                        )
                    )
                }

                _status.update { it.copy(isBusy = false, busyMessage = "") }
                showToast("Aligned non-destructively! Original take preserved.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Alignment failed", e)
                showError("Alignment failed: ${e.localizedMessage ?: "unknown DSP error"}")
            }
        }
    }

    fun restoreOriginalVocal(clipId: Long) {
        viewModelScope.launch {
            val clip = dao.getClipById(clipId) ?: return@launch
            val origFile = File(clip.originalFilePath)
            if (!origFile.exists()) {
                showError("Original audio file is missing.")
                return@launch
            }
            pushUndoSnapshot("Restore Original Vocal")
            val pcm = withContext(Dispatchers.IO) { WavCodec.readWav(origFile) }
            val peaks = WavCodec.buildWaveformPeaks(pcm.toMono(), 180)
            dao.updateClip(
                clip.copy(
                    activeFilePath = clip.originalFilePath,
                    startMs = 0L,
                    trimStartMs = 0L,
                    trimEndMs = 0L,
                    pitchSemitones = 0f,
                    stretchRatio = 1.0f,
                    isAlignedCopy = false,
                    waveformCsv = peaks.joinToString(",") { "%.3f".format(it) },
                )
            )
            showToast("Original unedited vocal restored.")
        }
    }

    fun createDoubleTrackLayer(vocalClipId: Long) {
        viewModelScope.launch {
            val projectId = _activeProjectId.value ?: return@launch
            val src = dao.getClipById(vocalClipId) ?: return@launch
            pushUndoSnapshot("Add Vocal Double Track")
            val doubleTrackId = getOrCreateTrack(projectId, TrackType.VOCAL_DOUBLE)
            // Classic stereo doubling micro-delay (18ms)
            dao.insertClip(
                src.copy(
                    id = 0,
                    trackId = doubleTrackId,
                    name = "${src.name} (Double)",
                    startMs = src.startMs + 18L,
                    gain = 0.65f,
                )
            )
            showToast("Double-track layer created (+18 ms pocket).")
        }
    }

    // ---- AI Intelligence Actions ----

    fun requestAiMixAnalysis() {
        runWithCostGate("AI Mix & Sync Analysis") {
            val report = _latestBeatReport.value ?: run {
                showError("Analyze a beat first before requesting AI mix insights.")
                return@runWithCostGate
            }
            val project = activeProject.value
            val provider = resolveProvider()
            _aiMixInsightState.value = AiTaskState.Loading("Running ${provider.type.label} analysis...")
            trackEngineJob("Mix & Sync Analysis", provider.type.label) {
                try {
                    val rawInsight = provider.analyzeMixAndSync(
                        beatReport = report,
                        alignmentReport = _latestAlignmentReport.value,
                        genre = project?.genre ?: "Pop / Hip-Hop",
                    )
                    val insight = AudioEngineV3Registry.validateMixInsight(rawInsight)
                    _aiMixInsightState.value = AiTaskState.Success(insight)
                    activeAnalyses.value.firstOrNull { it.sourceKind == "BEAT" }?.let {
                        dao.updateAnalysisInsight(it.id, insight.summary)
                    }
                    "Validated summary ready"
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "AI mix analysis failed", e)
                    _aiMixInsightState.value = AiTaskState.Error(e.localizedMessage ?: "AI analysis failed.")
                    throw e
                }
            }
        }
    }

    fun generateVocalBlueprint(
        concept: String,
        genre: String,
        voiceMode: VocalVoiceMode,
        delivery: VocalDeliveryStyle,
        enableHarmonies: Boolean,
        enableDoubles: Boolean,
        enableAdlibs: Boolean,
    ) {
        runWithCostGate("Vocal Blueprint (${delivery.label})") {
            val project = activeProject.value
            val bpm = project?.bpm ?: _latestBeatReport.value?.bpm ?: 120f
            val key = project?.musicalKey ?: _latestBeatReport.value?.musicalKey ?: "A"
            val scale = project?.scale ?: _latestBeatReport.value?.scale ?: "Minor"
            val provider = resolveProvider()

            _aiVocalBlueprintState.value = AiTaskState.Loading("Crafting ${delivery.label} blueprint via ${provider.type.label}...")
            trackEngineJob("Vocal Blueprint", provider.type.label) {
                try {
                    val rawBlueprint = provider.generateVocalBlueprint(
                        concept = concept.ifBlank { "Late night city lights anthem" },
                        genre = genre.ifBlank { project?.genre ?: "R&B / Pop" },
                        voiceMode = voiceMode,
                        delivery = delivery,
                        bpm = bpm,
                        musicalKey = key,
                        scale = scale,
                        enableHarmonies = enableHarmonies,
                        enableDoubles = enableDoubles,
                        enableAdlibs = enableAdlibs,
                        onStreamChunk = { partial ->
                            if (partial.length > 10) {
                                _aiVocalBlueprintState.value = AiTaskState.Streaming("Streaming blueprint (${partial.length} chars)...")
                            }
                        },
                    )
                    val blueprint = AudioEngineV3Registry.validateBlueprint(rawBlueprint)
                    _aiVocalBlueprintState.value = AiTaskState.Success(blueprint)
                    "${blueprint.sections.size} sections generated"
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "Vocal blueprint failed", e)
                    _aiVocalBlueprintState.value = AiTaskState.Error(e.localizedMessage ?: "Vocal blueprint generation failed.")
                    throw e
                }
            }
        }
    }

    // ---- Multitrack DAW Editing (Non-Destructive + Undo/Redo) ----

    fun selectClip(clipId: Long?) {
        _selectedClipId.value = clipId
    }

    fun selectTrack(trackId: Long?) {
        _selectedTrackId.value = trackId
    }

    fun togglePlayback() {
        if (engine.isPlaying.value) {
            engine.pause()
        } else {
            val proj = activeProject.value ?: return
            val tracks = activeTracks.value
            val clips = activeClips.value
            val notes = activeMidiNotes.value
            if (clips.isEmpty() && notes.isEmpty()) {
                showToast(
                    if (_settings.value.language == AppLanguage.TR) "Önce beat/vokal klibi veya MIDI notası ekleyin."
                    else "Add a beat/vocal clip or MIDI note first."
                )
                return
            }
            engine.playMix(
                project = proj,
                tracks = tracks,
                clips = clips,
                startAtMs = engine.playheadMs.value,
                midiNotes = notes,
                automationPoints = activeAutomationPoints.value,
            )
        }
    }

    fun pausePlayback() = engine.pause()

    fun stopPlayback() = engine.stop()

    fun rewindPlayback() = engine.seekTo(0L)

    fun toggleMetronome() {
        engine.setMetronomeEnabled(!engine.metronomeEnabled.value)
    }

    fun seekPlayhead(ms: Long) {
        engine.seekTo(ms)
    }

    fun setLooping(enabled: Boolean) {
        engine.setLooping(enabled)
    }

    fun updateTrack(track: TrackEntity, recordUndo: Boolean = false) {
        viewModelScope.launch {
            if (recordUndo) pushUndoSnapshot("Update Track ${track.name}")
            dao.updateTrack(track)
        }
    }

    fun updateClip(clip: ClipEntity, recordUndo: Boolean = true) {
        viewModelScope.launch {
            if (recordUndo) pushUndoSnapshot("Edit Clip ${clip.name}")
            dao.updateClip(clip)
        }
    }

    fun splitSelectedClipAtPlayhead() {
        val clipId = _selectedClipId.value ?: return
        viewModelScope.launch {
            val clip = dao.getClipById(clipId) ?: return@launch
            val playMs = engine.playheadMs.value
            val visibleDur = clip.sourceDurationMs - clip.trimStartMs - clip.trimEndMs
            val relPos = playMs - clip.startMs
            if (relPos <= 200L || relPos >= visibleDur - 200L) {
                showToast("Move playhead inside the selected clip to split.")
                return@launch
            }
            pushUndoSnapshot("Split Clip")
            val firstPart = clip.copy(
                trimEndMs = clip.trimEndMs + (visibleDur - relPos),
                name = "${clip.name.substringBefore(" [")} [A]",
            )
            val secondPart = clip.copy(
                id = 0,
                startMs = playMs,
                trimStartMs = clip.trimStartMs + relPos,
                name = "${clip.name.substringBefore(" [")} [B]",
            )
            dao.updateClip(firstPart)
            dao.insertClip(secondPart)
            showToast("Clip split non-destructively at ${playMs / 1000.0}s.")
        }
    }

    fun duplicateSelectedClip() {
        val clipId = _selectedClipId.value ?: return
        viewModelScope.launch {
            val clip = dao.getClipById(clipId) ?: return@launch
            pushUndoSnapshot("Duplicate Clip")
            val visibleDur = (clip.sourceDurationMs - clip.trimStartMs - clip.trimEndMs).coerceAtLeast(250L)
            val newId = dao.insertClip(
                clip.copy(
                    id = 0,
                    startMs = clip.startMs + visibleDur,
                    name = "${clip.name} Copy",
                )
            )
            _selectedClipId.value = newId
            showToast("Clip duplicated.")
        }
    }

    fun deleteSelectedClip() {
        val clipId = _selectedClipId.value ?: return
        viewModelScope.launch {
            val clip = dao.getClipById(clipId) ?: return@launch
            pushUndoSnapshot("Delete Clip")
            dao.deleteClip(clip)
            _selectedClipId.value = null
            showToast("Clip removed (original audio preserved on disk).")
        }
    }

    fun nudgeSelectedClip(deltaMs: Long) {
        val clipId = _selectedClipId.value ?: return
        viewModelScope.launch {
            val clip = dao.getClipById(clipId) ?: return@launch
            pushUndoSnapshot("Move Clip")
            dao.updateClip(clip.copy(startMs = (clip.startMs + deltaMs).coerceAtLeast(0L)))
        }
    }

    fun addEmptyTrack(type: TrackType) {
        viewModelScope.launch {
            val projectId = ensureActiveProject()
            val existing = dao.getTracks(projectId)
            val color = trackColorForType(type)
            pushUndoSnapshot("Add Track")
            val id = dao.insertTrack(
                TrackEntity(
                    projectId = projectId,
                    name = "${type.label} ${existing.size + 1}",
                    trackType = type.name,
                    colorHex = color,
                    orderIndex = existing.size,
                    groupName = trackGroupForType(type),
                )
            )
            _selectedTrackId.value = id
            showToast("Added ${type.label} track.")
        }
    }

    // ---- Audio Engine V3: Instruments, Bass, 7-Band EQ & FX Rack ----

    fun previewSynth(params: SynthParams, playChord: Boolean) {
        viewModelScope.launch {
            val pcm = withContext(Dispatchers.Default) {
                SynthInstrument.renderSynthBuffer(params.copy(durationSec = params.durationSec.coerceAtMost(2.2f)), playChord)
            }
            engine.previewBuffer(pcm)
        }
    }

    fun renderSynthToTrack(params: SynthParams, playChord: Boolean, clipLabel: String) {
        viewModelScope.launch {
            val projectId = ensureActiveProject()
            val trackType = if (params.baseFreqHz <= 120f) TrackType.BASS else TrackType.SYNTH
            _status.update { it.copy(isBusy = true, busyMessage = "Synthesizing $clipLabel...") }
            try {
                val trackId = getOrCreateTrack(projectId, trackType)
                val outFile = File(audioDir, "synth_${System.currentTimeMillis()}.wav")
                val pcm = withContext(Dispatchers.Default) {
                    val buf = SynthInstrument.renderSynthBuffer(params, playChord)
                    WavCodec.writeWav(outFile, buf.left, buf.right, buf.sampleRate, 16)
                    buf
                }
                val peaks = WavCodec.buildWaveformPeaks(pcm.toMono(), 160)
                pushUndoSnapshot("Add Synth Clip")
                val cid = dao.insertClip(
                    ClipEntity(
                        trackId = trackId,
                        name = clipLabel.ifBlank { "${params.waveform.label} Clip" },
                        originalFilePath = outFile.absolutePath,
                        activeFilePath = outFile.absolutePath,
                        startMs = engine.playheadMs.value,
                        sourceDurationMs = pcm.durationMs,
                        waveformCsv = peaks.joinToString(",") { "%.3f".format(it) },
                    )
                )
                _selectedClipId.value = cid
                _status.update { it.copy(isBusy = false, busyMessage = "") }
                showToast("Rendered '$clipLabel' to ${trackType.label} track.")
            } catch (e: Exception) {
                Log.e(TAG, "renderSynthToTrack failed", e)
                showError("Synth render failed: ${e.localizedMessage}")
            }
        }
    }

    fun applyFxToTrack(trackId: Long, fx: TrackFxSettings) {
        viewModelScope.launch {
            val pid = _activeProjectId.value ?: return@launch
            val track = dao.getTracks(pid).firstOrNull { it.id == trackId } ?: return@launch
            pushUndoSnapshot("Apply V3 FX to ${track.name}")
            dao.updateTrack(
                track.copy(
                    eqLowDb = fx.eqLowDb,
                    eqMidDb = fx.eqMidDb,
                    eqHighDb = fx.eqHighDb,
                    graphicEqCsv = fx.graphicEqBandsDb.take(7).joinToString(",") { "%.1f".format(it) },
                    bassEnhance = fx.bassEnhance,
                    subBassMix = fx.subBassMix,
                    compThresholdDb = fx.compThresholdDb,
                    compRatio = fx.compRatio,
                    compEnabled = fx.compEnabled,
                    reverbMix = fx.reverbMix,
                    delayMs = fx.delayMs,
                    delayFeedback = fx.delayFeedback,
                    delayMix = fx.delayMix,
                    chorusMix = fx.chorusMix,
                    saturationDrive = fx.saturationDrive,
                    stereoWidth = fx.stereoWidth,
                    noiseGateDb = fx.noiseGateDb,
                )
            )
            showToast(if (_settings.value.language == AppLanguage.TR) "V3 FX zinciri '${track.name}' kanalına uygulandı." else "V3 FX chain applied to '${track.name}'.")
        }
    }

    // ---- Audio Tools: Stem Separation & Batch Converter ----

    fun separateAudioFromUri(uri: Uri) {
        viewModelScope.launch {
            _status.update { it.copy(isBusy = true, busyMessage = "Separating stems locally (DSP)...") }
            trackEngineJob("Stem Separation", "Local DSP") {
                try {
                    val asset = decoder.decodeFromUri(uri, 44100)
                    val stemsDir = File(context.filesDir, "stems")
                    val result = withContext(Dispatchers.Default) {
                        AudioToolsEngine.separateStems(asset.pcm, asset.displayName, stemsDir)
                    }
                    _lastStemsResult.value = result
                    _status.update { it.copy(isBusy = false, busyMessage = "") }
                    showToast("Separated 4 stems locally.")
                    "Vocals/Inst/Bass/Drums ready"
                } catch (e: Exception) {
                    showError("Stem separation failed: ${e.localizedMessage}")
                    throw e
                }
            }
        }
    }

    fun separateActiveBeat() {
        viewModelScope.launch {
            val pid = _activeProjectId.value ?: run {
                showError("Open a project with an instrumental beat first.")
                return@launch
            }
            val beatTrackIds = dao.getTracks(pid).filter { it.trackType == TrackType.BEAT.name }.map { it.id }.toSet()
            val beatClip = dao.getClipsForProject(pid).firstOrNull { it.trackId in beatTrackIds } ?: run {
                showError("No beat clip found in the active project.")
                return@launch
            }
            _status.update { it.copy(isBusy = true, busyMessage = "Separating active beat into stems...") }
            trackEngineJob("Stem Separation", "Local DSP") {
                try {
                    val stemsDir = File(context.filesDir, "stems")
                    val result = withContext(Dispatchers.Default) {
                        val pcm = WavCodec.readWav(File(beatClip.activeFilePath))
                        AudioToolsEngine.separateStems(pcm, beatClip.name, stemsDir)
                    }
                    _lastStemsResult.value = result
                    _status.update { it.copy(isBusy = false, busyMessage = "") }
                    showToast("Separated '${beatClip.name}' into 4 stems.")
                    "4 stems created"
                } catch (e: Exception) {
                    showError("Stem separation failed: ${e.localizedMessage}")
                    throw e
                }
            }
        }
    }

    fun addStemFileToDaw(file: File, label: String, trackType: TrackType) {
        viewModelScope.launch {
            if (!file.exists()) {
                showError("Stem file not found on disk.")
                return@launch
            }
            val pid = ensureActiveProject()
            val trackId = getOrCreateTrack(pid, trackType)
            val pcm = withContext(Dispatchers.IO) { WavCodec.readWav(file) }
            val peaks = WavCodec.buildWaveformPeaks(pcm.toMono(), 160)
            pushUndoSnapshot("Add Stem $label")
            dao.insertClip(
                ClipEntity(
                    trackId = trackId,
                    name = label,
                    originalFilePath = file.absolutePath,
                    activeFilePath = file.absolutePath,
                    startMs = 0L,
                    sourceDurationMs = pcm.durationMs,
                    waveformCsv = peaks.joinToString(",") { "%.3f".format(it) },
                )
            )
            showToast("Added '$label' to DAW (${trackType.label}).")
        }
    }

    fun batchConvertUris(uris: List<Uri>, format: ExportFormat, sampleRate: Int, mono: Boolean) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _status.update { it.copy(isBusy = true, busyMessage = "Converting ${uris.size} file(s)...") }
            trackEngineJob("Batch Convert (${uris.size})", format.label) {
                try {
                    val outDir = File(context.filesDir, "converted")
                    val results = mutableListOf<ConvertedAudioResult>()
                    for (uri in uris) {
                        val asset = decoder.decodeFromUri(uri, sampleRate)
                        val r = withContext(Dispatchers.Default) {
                            AudioToolsEngine.convertBuffer(asset.pcm, asset.displayName, outDir, format, sampleRate, mono)
                        }
                        results.add(r)
                    }
                    _convertedResults.value = results + _convertedResults.value.take(20)
                    _status.update { it.copy(isBusy = false, busyMessage = "") }
                    showToast("Converted ${results.size} file(s) to ${format.label}.")
                    "${results.size} converted"
                } catch (e: Exception) {
                    showError("Batch conversion failed: ${e.localizedMessage}")
                    throw e
                }
            }
        }
    }

    // ---- Full Project ZIP Backup & Restore ----

    fun exportFullProjectZip() {
        viewModelScope.launch {
            val pid = _activeProjectId.value ?: run {
                showError("Open a project first to create a ZIP backup.")
                return@launch
            }
            _status.update { it.copy(isBusy = true, busyMessage = "Packing GOAT_PROJECT_BACKUP.zip...") }
            try {
                val res = backupManager.exportProjectZip(pid)
                _lastBackupExport.value = res
                _status.update { it.copy(isBusy = false, busyMessage = "") }
                showToast("ZIP backup ready (${res.fileSizeBytes / 1024} KB, zero secrets included).")
            } catch (e: Exception) {
                Log.e(TAG, "exportFullProjectZip failed", e)
                showError("ZIP backup failed: ${e.localizedMessage}")
            }
        }
    }

    fun importFullProjectZip(uri: Uri) {
        viewModelScope.launch {
            _status.update { it.copy(isBusy = true, busyMessage = "Validating & restoring ZIP backup...") }
            try {
                val res = backupManager.importProjectZip(uri)
                _lastBackupImport.value = res
                _activeProjectId.value = res.projectId
                prefs.edit().putLong("last_project_id", res.projectId).apply()
                _status.update { it.copy(isBusy = false, busyMessage = "") }
                val warnText = if (res.missingReferences.isNotEmpty()) " (${res.missingReferences.size} missing audio refs)" else ""
                showToast("Restored '${res.projectName}'$warnText.")
            } catch (e: Exception) {
                Log.e(TAG, "importFullProjectZip failed", e)
                showError("ZIP restore failed: ${e.localizedMessage}")
            }
        }
    }

    fun updateProjectMaster(project: ProjectEntity) {
        viewModelScope.launch {
            dao.updateProject(project.copy(updatedAtMs = System.currentTimeMillis()))
        }
    }

    private suspend fun pushUndoSnapshot(label: String) {
        val pid = _activeProjectId.value ?: return
        val snap = DawSnapshot(
            tracks = dao.getTracks(pid),
            clips = dao.getClipsForProject(pid),
            label = label,
        )
        undoRedo.push(snap)
        syncUndoRedoFlags()
    }

    fun undo() {
        viewModelScope.launch {
            val pid = _activeProjectId.value ?: return@launch
            val current = DawSnapshot(dao.getTracks(pid), dao.getClipsForProject(pid), "Current")
            val prev = undoRedo.undo(current) ?: return@launch
            restoreSnapshot(pid, prev)
            syncUndoRedoFlags()
            showToast("Undid: ${prev.label}")
        }
    }

    fun redo() {
        viewModelScope.launch {
            val pid = _activeProjectId.value ?: return@launch
            val current = DawSnapshot(dao.getTracks(pid), dao.getClipsForProject(pid), "Current")
            val next = undoRedo.redo(current) ?: return@launch
            restoreSnapshot(pid, next)
            syncUndoRedoFlags()
            showToast("Redid: ${next.label}")
        }
    }

    private suspend fun restoreSnapshot(projectId: Long, snapshot: DawSnapshot) {
        dao.deleteClipsForProject(projectId)
        dao.deleteTracksForProject(projectId)
        snapshot.tracks.forEach { dao.insertTrack(it) }
        snapshot.clips.forEach { dao.insertClip(it) }
    }

    private fun syncUndoRedoFlags() {
        _canUndo.value = undoRedo.canUndo
        _canRedo.value = undoRedo.canRedo
    }

    // ---- Subscription-Free Export ----

    fun exportCurrentProject(
        format: ExportFormat,
        target: ExportTarget,
        sampleRate: Int,
        bitrateKbps: Int,
        mono: Boolean = false,
        normalization: NormalizationMode = NormalizationMode.NONE,
        specificTrackId: Long? = null,
    ) {
        viewModelScope.launch {
            val proj = activeProject.value ?: run {
                showError("Open a project with audio clips to export.")
                return@launch
            }
            val tracks = activeTracks.value
            val clips = activeClips.value
            if (clips.isEmpty()) {
                showError("Add at least one audio clip before exporting.")
                return@launch
            }
            _status.update { it.copy(isBusy = true, busyMessage = "Rendering ${format.label} (${target.label})...") }
            try {
                val res = exporter.exportProject(
                    project = proj,
                    tracks = tracks,
                    clips = clips,
                    format = format,
                    target = target,
                    sampleRate = sampleRate,
                    bitrateKbps = bitrateKbps,
                    mono = mono,
                    normalization = normalization,
                    specificTrackId = specificTrackId,
                )
                _lastExportResult.value = res
                dao.insertExportHistory(
                    ExportHistoryEntity(
                        projectId = proj.id,
                        fileName = res.fileName,
                        filePath = res.filePath,
                        formatLabel = format.label,
                        targetLabel = if (specificTrackId != null) {
                            tracks.firstOrNull { it.id == specificTrackId }?.name ?: "Track"
                        } else target.label,
                        sampleRate = sampleRate,
                        durationMs = res.durationMs,
                        fileSizeBytes = res.fileSizeBytes,
                    )
                )
                _status.update { it.copy(isBusy = false, busyMessage = "") }
                showToast("Exported ${res.fileName} (${res.fileSizeBytes / 1024} KB)")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Export failed", e)
                showError("Export failed: ${e.localizedMessage ?: "codec error"}")
            }
        }
    }

    fun buildShareIntent(filePath: String, mimeType: String): Intent =
        exporter.buildShareIntent(filePath, mimeType)

    // ---- Model Lab (Controlled Quality Improvement) ----

    fun runModelLabBenchmark() {
        viewModelScope.launch {
            _benchmarkRunning.value = true
            try {
                val (beforeMs, afterMs) = withContext(Dispatchers.Default) {
                    VocalAlignmentEngine.runSelfBenchmark()
                }
                _lastBenchmarkDelta.value = beforeMs to afterMs
                val active = dao.getActiveModelVersion()
                if (active != null) {
                    dao.insertModelVersion(
                        active.copy(avgAlignmentErrorMs = afterMs, validatedAtMs = System.currentTimeMillis())
                    )
                }
                dao.insertEvaluationLog(
                    EvaluationLogEntity(
                        category = "ALIGNMENT_BENCHMARK",
                        modelVersion = active?.versionId ?: "goat-align-1.2",
                        summary = "Self-evaluation test: avg error ${"%.1f".format(beforeMs)} ms → ${"%.1f".format(afterMs)} ms",
                        metricBeforeMs = beforeMs,
                        metricAfterMs = afterMs,
                        userApproved = true,
                        consentedForImprovement = true,
                    )
                )
                showToast("Benchmark complete: ${"%.1f".format(beforeMs)} ms → ${"%.1f".format(afterMs)} ms")
            } catch (e: Exception) {
                showError("Benchmark error: ${e.localizedMessage}")
            } finally {
                _benchmarkRunning.value = false
            }
        }
    }

    fun activateModelVersion(version: ModelVersionEntity) {
        viewModelScope.launch {
            dao.activateModelVersion(version.versionId, version.engineType)
            showToast("Activated ${version.displayName}. Rollback remains available.")
        }
    }

    fun requestModelLabAdvice() {
        viewModelScope.launch {
            val active = modelVersions.value.firstOrNull { it.isActive }
            val logs = evaluationLogs.value
            val latestBench = logs.firstOrNull { it.category == "ALIGNMENT_BENCHMARK" }
            val provider = resolveProvider()
            _aiModelAdviceState.value = AiTaskState.Loading("Analyzing evaluation logs via ${provider.type.label}...")
            try {
                val advice = provider.suggestModelImprovements(
                    activeVersion = active?.versionId ?: "goat-align-1.2",
                    avgBeforeMs = latestBench?.metricBeforeMs ?: 0f,
                    avgAfterMs = latestBench?.metricAfterMs ?: 0f,
                    recentLogs = logs.map { "${it.category}: ${it.summary}" },
                )
                _aiModelAdviceState.value = AiTaskState.Success(advice)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _aiModelAdviceState.value = AiTaskState.Error(e.localizedMessage ?: "Failed to generate recommendations.")
            }
        }
    }

    fun clearEvaluationLogs() {
        viewModelScope.launch {
            dao.clearEvaluationLogs()
            showToast("Evaluation logs cleared.")
        }
    }

    // ==================== V4.2 FEATURES ====================

    fun triggerDrumPad(kind: DrumPadKind, recordToTrack: Boolean = false, velocity: Float = 0.9f) {
        viewModelScope.launch(Dispatchers.Default) {
            val pcm = DrumAndKeyboardSynth.synthesizeDrumPad(kind, velocity, 44100)
            engine.previewBuffer(pcm)
            if (recordToTrack) {
                val trackId = _selectedTrackId.value ?: activeTracks.value.firstOrNull {
                    it.trackType == TrackType.DRUMS.name
                }?.id ?: getOrCreateTrack(ensureActiveProject(), TrackType.DRUMS)
                dao.insertMidiNote(
                    MidiNoteEntity(
                        trackId = trackId,
                        pitch = kind.midiPitch,
                        startMs = engine.playheadMs.value,
                        durationMs = 240L,
                        velocity = velocity,
                        instrumentKind = "DRUM",
                    )
                )
            }
        }
    }

    fun triggerPianoKey(midiPitch: Int, recordToTrack: Boolean = false, velocity: Float = 0.85f) {
        viewModelScope.launch(Dispatchers.Default) {
            val pcm = DrumAndKeyboardSynth.synthesizeKeyNote(midiPitch, 320, velocity, 44100)
            engine.previewBuffer(pcm)
            if (recordToTrack) {
                val trackId = _selectedTrackId.value ?: activeTracks.value.firstOrNull {
                    it.trackType == TrackType.SYNTH.name
                }?.id ?: getOrCreateTrack(ensureActiveProject(), TrackType.SYNTH)
                dao.insertMidiNote(
                    MidiNoteEntity(
                        trackId = trackId,
                        pitch = midiPitch,
                        startMs = engine.playheadMs.value,
                        durationMs = 300L,
                        velocity = velocity,
                        instrumentKind = "SYNTH",
                    )
                )
            }
        }
    }

    fun toggleMidiNote(trackId: Long, pitch: Int, startMs: Long, durationMs: Long = 250L, kind: String = "SYNTH") {
        viewModelScope.launch {
            val existing = activeMidiNotes.value.firstOrNull {
                it.trackId == trackId && it.pitch == pitch && kotlin.math.abs(it.startMs - startMs) < 80L
            }
            if (existing != null) {
                dao.deleteMidiNote(existing)
            } else {
                dao.insertMidiNote(
                    MidiNoteEntity(
                        trackId = trackId,
                        pitch = pitch,
                        startMs = startMs,
                        durationMs = durationMs,
                        velocity = 0.86f,
                        instrumentKind = kind,
                    )
                )
            }
        }
    }

    fun clearMidiForTrack(trackId: Long) {
        viewModelScope.launch {
            dao.clearMidiNotesForTrack(trackId)
            showToast(if (_settings.value.language == AppLanguage.TR) "MIDI desen temizlendi." else "MIDI pattern cleared.")
        }
    }

    fun addAutomationPoint(trackId: Long, paramKey: String, timeMs: Long, value: Float) {
        viewModelScope.launch {
            dao.insertAutomationPoint(
                AutomationPointEntity(
                    trackId = trackId,
                    paramKey = paramKey,
                    timeMs = timeMs.coerceAtLeast(0L),
                    value = value.coerceIn(0f, 1f),
                )
            )
        }
    }

    fun clearAutomation(trackId: Long, paramKey: String) {
        viewModelScope.launch {
            dao.clearAutomation(trackId, paramKey)
        }
    }

    fun updateProjectBpm(newBpm: Float) {
        viewModelScope.launch {
            val proj = activeProject.value ?: return@launch
            dao.updateProject(proj.copy(bpm = newBpm.coerceIn(40f, 240f), updatedAtMs = System.currentTimeMillis()))
        }
    }

    fun applyFxPresetToTrack(trackId: Long, presetId: String, fx: TrackFxSettings, presetName: String) {
        viewModelScope.launch {
            val track = activeTracks.value.firstOrNull { it.id == trackId } ?: return@launch
            pushUndoSnapshot("Apply FX Preset $presetName")
            dao.updateTrack(
                track.copy(
                    eqLowDb = fx.eqLowDb,
                    eqMidDb = fx.eqMidDb,
                    eqHighDb = fx.eqHighDb,
                    graphicEqCsv = fx.graphicEqBandsDb.joinToString(",") { "%.1f".format(it) },
                    bassEnhance = fx.bassEnhance,
                    subBassMix = fx.subBassMix,
                    compThresholdDb = fx.compThresholdDb,
                    compRatio = fx.compRatio,
                    compEnabled = fx.compEnabled,
                    reverbMix = fx.reverbMix,
                    delayMs = fx.delayMs,
                    delayFeedback = fx.delayFeedback,
                    delayMix = fx.delayMix,
                    chorusMix = fx.chorusMix,
                    saturationDrive = fx.saturationDrive,
                    stereoWidth = fx.stereoWidth,
                    noiseGateDb = fx.noiseGateDb,
                )
            )
            _selectedFxPresetId.value = presetId
            showToast(
                if (_settings.value.language == AppLanguage.TR) "'$presetName' efekti '${track.name}' kanalına uygulandı."
                else "Applied '$presetName' to '${track.name}'."
            )
        }
    }

    fun saveCustomFxPreset(name: String, category: String, description: String, fx: TrackFxSettings) {
        viewModelScope.launch {
            dao.insertCustomFxPreset(
                CustomFxPresetEntity(
                    name = name.ifBlank { "Custom Preset" },
                    category = category,
                    description = description,
                    eqLowDb = fx.eqLowDb,
                    eqMidDb = fx.eqMidDb,
                    eqHighDb = fx.eqHighDb,
                    graphicEqCsv = fx.graphicEqBandsDb.joinToString(",") { "%.1f".format(it) },
                    bassEnhance = fx.bassEnhance,
                    subBassMix = fx.subBassMix,
                    compThresholdDb = fx.compThresholdDb,
                    compRatio = fx.compRatio,
                    compEnabled = fx.compEnabled,
                    reverbMix = fx.reverbMix,
                    delayMs = fx.delayMs,
                    delayFeedback = fx.delayFeedback,
                    delayMix = fx.delayMix,
                    chorusMix = fx.chorusMix,
                    saturationDrive = fx.saturationDrive,
                    stereoWidth = fx.stereoWidth,
                    noiseGateDb = fx.noiseGateDb,
                    limiterCeilingDb = fx.limiterCeilingDb,
                    limiterEnabled = fx.limiterEnabled,
                )
            )
            showToast(if (_settings.value.language == AppLanguage.TR) "Özel FX preset kaydedildi." else "Custom FX preset saved.")
        }
    }

    fun deleteCustomFxPreset(preset: CustomFxPresetEntity) {
        viewModelScope.launch {
            dao.deleteCustomFxPreset(preset)
        }
    }

    fun applyStyleTemplate(template: StyleTemplate, chosenBpm: Float) {
        viewModelScope.launch {
            val projectId = ensureActiveProject()
            val proj = dao.getProjectById(projectId) ?: return@launch
            dao.updateProject(
                proj.copy(
                    genre = template.name,
                    bpm = chosenBpm.coerceIn(template.bpmMin, template.bpmMax),
                    musicalKey = template.musicalKeySuggestion,
                    scale = template.scaleSuggestion,
                    updatedAtMs = System.currentTimeMillis(),
                )
            )
            val tracks = dao.getTracks(projectId)
            val recommended = FxPresetLibrary.findById(template.recommendedPresetId)
            val targetTrack = tracks.firstOrNull {
                it.trackType == TrackType.VOCAL_LEAD.name || it.trackType == TrackType.AI_VOCAL.name
            } ?: tracks.firstOrNull()
            if (recommended != null && targetTrack != null) {
                val fx = recommended.settings.copy(stereoWidth = template.stereoWidth)
                dao.updateTrack(
                    targetTrack.copy(
                        eqLowDb = fx.eqLowDb,
                        eqMidDb = fx.eqMidDb,
                        eqHighDb = fx.eqHighDb,
                        graphicEqCsv = fx.graphicEqBandsDb.joinToString(",") { "%.1f".format(it) },
                        bassEnhance = fx.bassEnhance,
                        subBassMix = fx.subBassMix,
                        compThresholdDb = fx.compThresholdDb,
                        compRatio = fx.compRatio,
                        compEnabled = fx.compEnabled,
                        reverbMix = fx.reverbMix,
                        delayMs = fx.delayMs,
                        delayFeedback = fx.delayFeedback,
                        delayMix = fx.delayMix,
                        chorusMix = fx.chorusMix,
                        saturationDrive = fx.saturationDrive,
                        stereoWidth = fx.stereoWidth,
                    )
                )
            }
            showToast(
                if (_settings.value.language == AppLanguage.TR)
                    "${template.name} şablonu uygulandı (${chosenBpm.toInt()} BPM, ${template.musicalKeySuggestion} ${template.scaleSuggestion})."
                else
                    "Applied ${template.name} (${chosenBpm.toInt()} BPM, ${template.musicalKeySuggestion} ${template.scaleSuggestion})."
            )
        }
    }

    fun importLocalModelWeights(model: LocalModelEntity, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            _status.update { it.copy(isBusy = true, busyMessage = "Verifying model file SHA-256...") }
            try {
                val modelsDir = File(context.filesDir, "models").apply { mkdirs() }
                val dest = File(modelsDir, "${model.modelId}.bin")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { out -> input.copyTo(out, 8192) }
                } ?: throw IllegalStateException("Could not open selected model file.")
                val sha = ModelHubManager.computeSha256(dest)
                val matches = model.expectedSha256.startsWith("user-provided") ||
                    model.expectedSha256.equals(sha, ignoreCase = true)
                dao.upsertLocalModel(
                    model.copy(
                        localPath = dest.absolutePath,
                        sizeBytes = dest.length(),
                        verifiedSha256 = sha,
                        status = if (matches) "VERIFIED" else "CORRUPT",
                        updatedAtMs = System.currentTimeMillis(),
                    )
                )
                showToast(
                    if (matches) "Model verified (SHA-256: ${sha.take(12)}…)"
                    else "Hash mismatch! Marked CORRUPT."
                )
            } catch (e: Exception) {
                showError("Model import error: ${e.localizedMessage}")
            } finally {
                _status.update { it.copy(isBusy = false, busyMessage = "") }
            }
        }
    }

    fun verifyInstalledModel(model: LocalModelEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            if (model.localPath.startsWith("internal://")) {
                showToast("${model.displayName}: Built-in verified.")
                return@launch
            }
            val file = File(model.localPath)
            if (!file.exists()) {
                dao.upsertLocalModel(model.copy(status = "CATALOG", localPath = "", verifiedSha256 = ""))
                showError("Local model file missing on disk.")
                return@launch
            }
            val sha = ModelHubManager.computeSha256(file)
            val ok = model.expectedSha256.startsWith("user-provided") ||
                model.expectedSha256.equals(sha, ignoreCase = true)
            dao.upsertLocalModel(model.copy(verifiedSha256 = sha, status = if (ok) "VERIFIED" else "CORRUPT"))
            showToast("SHA-256 checked: ${sha.take(14)}… (${if (ok) "OK" else "MISMATCH"})")
        }
    }

    fun removeLocalModelFile(model: LocalModelEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            if (!model.localPath.startsWith("internal://") && model.localPath.isNotBlank()) {
                runCatching { File(model.localPath).delete() }
                dao.upsertLocalModel(model.copy(localPath = "", verifiedSha256 = "", status = "CATALOG"))
                showToast("${model.displayName} removed from device.")
            } else {
                showToast("Built-in engine cannot be removed.")
            }
        }
    }

    fun addExternalReference(platform: String, title: String, artist: String, url: String, notes: String) {
        viewModelScope.launch {
            if (title.isBlank() || url.isBlank()) {
                showError("Please provide both title and official URL.")
                return@launch
            }
            val trimmedUrl = url.trim()
            if (!trimmedUrl.startsWith("https://") && !trimmedUrl.startsWith("http://")) {
                showError("Reference URL must start with https:// or http://")
                return@launch
            }
            dao.insertExternalReference(
                ExternalReferenceEntity(
                    projectId = _activeProjectId.value,
                    platform = platform,
                    title = title.trim(),
                    artist = artist.trim(),
                    url = trimmedUrl,
                    notes = notes.trim(),
                )
            )
            showToast(if (_settings.value.language == AppLanguage.TR) "Referans bağlantı kaydedildi (ses indirilmedi)." else "Reference link saved (no stream audio downloaded).")
        }
    }

    fun deleteExternalReference(ref: ExternalReferenceEntity) {
        viewModelScope.launch {
            dao.deleteExternalReference(ref)
        }
    }

    fun setRegionCountryCode(code: String) {
        updateSettings(_settings.value.copy(regionCountryCode = code))
    }

    fun availableStorageBytes(): Long = ModelHubManager.availableStorageBytes(context)

    fun previewAudioFile(path: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val file = File(path)
            if (!file.exists()) return@launch
            val pcm = WavCodec.readWav(file)
            engine.previewBuffer(pcm)
        }
    }

    private suspend fun ensureActiveProject(): Long {
        _activeProjectId.value?.let { id ->
            if (dao.getProjectById(id) != null) return id
        }
        val pid = dao.insertProject(
            ProjectEntity(
                name = "Untitled Studio Session",
                genre = "Hip-Hop / R&B",
                sampleRate = _settings.value.defaultSampleRate,
            )
        )
        dao.insertTrack(TrackEntity(projectId = pid, name = "Instrumental", trackType = TrackType.BEAT.name, colorHex = 0xFFF5A623, orderIndex = 0))
        dao.insertTrack(TrackEntity(projectId = pid, name = "Lead Vocal", trackType = TrackType.VOCAL_LEAD.name, colorHex = 0xFF00D4FF, orderIndex = 1, compEnabled = true))
        _activeProjectId.value = pid
        prefs.edit().putLong("last_project_id", pid).apply()
        return pid
    }

    private suspend fun getOrCreateTrack(projectId: Long, type: TrackType): Long {
        val tracks = dao.getTracks(projectId)
        tracks.firstOrNull { it.trackType == type.name }?.let { return it.id }
        return dao.insertTrack(
            TrackEntity(
                projectId = projectId,
                name = type.label,
                trackType = type.name,
                colorHex = trackColorForType(type),
                orderIndex = tracks.size,
                groupName = trackGroupForType(type),
            )
        )
    }

    private fun trackColorForType(type: TrackType): Long = when (type) {
        TrackType.BEAT -> 0xFFF5A623
        TrackType.VOCAL_LEAD, TrackType.RECORDED_VOCAL -> 0xFF00D4FF
        TrackType.AI_VOCAL -> 0xFF42A5F5
        TrackType.VOCAL_DOUBLE -> 0xFF10E584
        TrackType.HARMONY -> 0xFF9B7BFF
        TrackType.ADLIB -> 0xFFFF6B8B
        TrackType.BASS -> 0xFFE53935
        TrackType.SYNTH -> 0xFFAB47BC
        TrackType.DRUMS -> 0xFFFF9800
        TrackType.EFFECTS -> 0xFF26A69A
        TrackType.IMPORTED_AUDIO -> 0xFFB0BEC5
    }

    private fun trackGroupForType(type: TrackType): String = when (type) {
        TrackType.VOCAL_LEAD, TrackType.VOCAL_DOUBLE, TrackType.HARMONY, TrackType.ADLIB,
        TrackType.AI_VOCAL, TrackType.RECORDED_VOCAL -> "Vocals"
        TrackType.BEAT, TrackType.BASS, TrackType.SYNTH, TrackType.DRUMS -> "Music"
        TrackType.EFFECTS -> "FX Bus"
        TrackType.IMPORTED_AUDIO -> "Main"
    }

    private suspend fun persistAnalysis(
        projectId: Long,
        sourceName: String,
        sourceKind: String,
        report: AudioAnalysisReport,
    ) {
        val secArr = JSONArray()
        report.sections.forEach { s ->
            secArr.put(
                JSONObject()
                    .put("label", s.label)
                    .put("startMs", s.startMs)
                    .put("endMs", s.endMs)
                    .put("energyDb", s.energyDb)
                    .put("onsetDensity", s.onsetDensity)
            )
        }
        dao.insertAnalysis(
            AnalysisEntity(
                projectId = projectId,
                sourceName = sourceName,
                sourceKind = sourceKind,
                bpm = report.bpm,
                bpmConfidence = report.bpmConfidence,
                musicalKey = report.musicalKey,
                scale = report.scale,
                timeSignature = report.timeSignature,
                durationMs = report.durationMs,
                peakDb = report.peakDb,
                rmsDb = report.rmsDb,
                sectionsJson = secArr.toString(),
                onsetsCsv = report.onsetTimesMs.take(200).joinToString(","),
                beatsCsv = report.beatGridMs.take(200).joinToString(","),
                engineVersion = report.engineVersion,
            )
        )
    }

    private fun AnalysisEntity.toDomainReport(): AudioAnalysisReport {
        val secArr = runCatching { JSONArray(sectionsJson) }.getOrDefault(JSONArray())
        val sections = (0 until secArr.length()).mapNotNull { idx ->
            val o = secArr.optJSONObject(idx) ?: return@mapNotNull null
            SongSection(
                label = o.optString("label", "Section"),
                startMs = o.optLong("startMs", 0L),
                endMs = o.optLong("endMs", 0L),
                energyDb = o.optDouble("energyDb", -18.0).toFloat(),
                onsetDensity = o.optDouble("onsetDensity", 1.0).toFloat(),
            )
        }
        return AudioAnalysisReport(
            bpm = bpm,
            bpmConfidence = bpmConfidence,
            musicalKey = musicalKey,
            scale = scale,
            keyConfidence = 0.8f,
            timeSignature = timeSignature,
            durationMs = durationMs,
            peakDb = peakDb,
            rmsDb = rmsDb,
            dynamicRangeDb = (peakDb - rmsDb).coerceAtLeast(0f),
            sampleRate = 44100,
            channels = 2,
            onsetTimesMs = onsetsCsv.split(",").mapNotNull { it.toLongOrNull() },
            beatGridMs = beatsCsv.split(",").mapNotNull { it.toLongOrNull() },
            sections = sections,
            pitchContourHz = emptyList(),
            waveformPeaks = emptyList(),
            engineVersion = engineVersion,
        )
    }

    override fun onCleared() {
        super.onCleared()
        engine.stop()
        recorder.stop()
    }
}
