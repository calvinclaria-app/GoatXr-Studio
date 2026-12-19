package com.example.domain

enum class StudioDestination(val label: String, val route: String) {
    HOME("Home", "home"),
    NEW_PROJECT("New Project", "new_project"),
    PROJECTS("Projects", "projects"),
    AI_MODELS("AI Models", "ai_models"),
    VOCAL_STUDIO("AI Vocal Studio", "vocal_studio"),
    ANALYZER("Beat Analyzer", "analyzer"),
    MODEL_LAB("Model Lab", "model_lab"),
    DAW("Multitrack DAW", "daw"),
    INSTRUMENTS("Bass, Synth & EQ", "instruments"),
    AUDIO_TOOLS("Audio Tools", "audio_tools"),
    STYLE_TEMPLATES("Style Templates", "style_templates"),
    FX_PRESETS("FX Presets", "fx_presets"),
    MODEL_HUB("Model Hub", "model_hub"),
    EXTERNAL_REFS("External Refs", "external_refs"),
    EXPORT_BACKUP("Export & ZIP", "export_backup"),
    SETTINGS("Settings", "settings"),
    ABOUT("About & Open Source", "about"),
}

enum class TrackType(val label: String) {
    BEAT("Instrumental"),
    VOCAL_LEAD("Lead Vocal"),
    VOCAL_DOUBLE("Double Track"),
    HARMONY("Harmony"),
    ADLIB("Ad-Libs"),
    AI_VOCAL("AI Vocal"),
    RECORDED_VOCAL("Recorded Vocal"),
    BASS("Bass"),
    SYNTH("Synth"),
    DRUMS("Drums"),
    EFFECTS("FX / Send"),
    IMPORTED_AUDIO("Imported Audio"),
}

enum class VocalVoiceMode(val label: String) {
    MALE("Male"),
    FEMALE("Female"),
    DUET("Both (Duet)"),
    LAYERED("Multi-Layer Choir"),
}

enum class VocalDeliveryStyle(val label: String, val guidance: String) {
    MELODIC_SINGING("Melodic Singing", "Sustained pitch contours, legato phrasing, sung intervals — never spoken-word."),
    RAP_RHYTHMIC("Rap / Rhythmic", "Percussive consonant pockets locked strictly to 16th-note subdivisions."),
    RNB_SOUL("R&B / Soul", "Melismatic runs, laid-back pocket feel, lush third/fifth harmonies."),
    POP_HOOK("Pop Hook", "High-energy anthem cadence with crisp double-tracked choruses."),
    EDM_DANCE("Electronic / Dance", "Bright soaring topline designed to cut cleanly over sidechained synths."),
    ROCK("Rock", "Gritty dynamic projection with power-chord vocal sustain."),
    CUSTOM("Custom Genre", "Tailored melodic phrasing matching user prompt."),
}

enum class AiProviderType(
    val label: String,
    val badge: String,
    val costTier: CostTier,
    val officialDocsUrl: String? = null,
    val requiresApiKey: Boolean = false,
    val supportsAudioGeneration: Boolean = false,
    val authMethods: String = "Local",
    val capabilitySummary: String = "Text/analysis only",
) {
    LOCAL_DSP_ONLY(
        label = "Local AI / DSP",
        badge = "Free • On-Device",
        costTier = CostTier.FREE_LOCAL,
        supportsAudioGeneration = false,
        authMethods = "No auth (offline DSP)",
        capabilitySummary = "Real DSP FX, alignment, 4-stem separation & synthesis",
    ),
    GEMINI_AI_LOGIC(
        label = "Google Gemini",
        badge = "Firebase AI Logic",
        costTier = CostTier.PROVIDER_CREDITS,
        officialDocsUrl = "https://ai.google.dev/gemini-api/docs",
        supportsAudioGeneration = false,
        authMethods = "Option A: Firebase App Check (no key)",
        capabilitySummary = "Lyrics, blueprints, mix diagnostics & analysis (text only — no vocal audio render)",
    ),
    OPENAI_COMPATIBLE(
        label = "ChatGPT / OpenAI",
        badge = "Official API Key",
        costTier = CostTier.EXTERNAL_API_BILLING,
        officialDocsUrl = "https://platform.openai.com/docs",
        requiresApiKey = true,
        supportsAudioGeneration = false,
        authMethods = "Option B: Official API key (Plus ≠ API)",
        capabilitySummary = "Lyrics, structure & mix advice (text only — no vocal audio render)",
    ),
    SUNO_WORKFLOW(
        label = "Suno (MCP)",
        badge = "Official MCP Bridge",
        costTier = CostTier.PROVIDER_CREDITS,
        officialDocsUrl = "https://api.suno.com/mcp",
        requiresApiKey = true,
        supportsAudioGeneration = true,
        authMethods = "Option A/B: Authorized MCP token",
        capabilitySummary = "Authorized song/vocal generation bridge when token is connected",
    ),
    ACE_MUSIC(
        label = "ACE Music",
        badge = "Official REST API",
        costTier = CostTier.EXTERNAL_API_BILLING,
        officialDocsUrl = "https://acemusic.ai/api-docs/",
        requiresApiKey = true,
        supportsAudioGeneration = true,
        authMethods = "Option B: Official API key",
        capabilitySummary = "External audio generation API (requires active credits & docs mapping)",
    ),
    LOCAL_MODEL_A(
        label = "Model A (Local Slot)",
        badge = "Local Weight Adapter",
        costTier = CostTier.FREE_LOCAL,
        supportsAudioGeneration = false,
        authMethods = "Option C: Local verified model weights",
        capabilitySummary = "Slot for user-installed open-weight separation/inference models",
    ),
    EXTERNAL_MODEL_B(
        label = "Model B (External API)",
        badge = "Custom REST Adapter",
        costTier = CostTier.EXTERNAL_API_BILLING,
        requiresApiKey = true,
        supportsAudioGeneration = false,
        authMethods = "Option B: Endpoint URL + API key",
        capabilitySummary = "OpenAI-compatible custom endpoint (text/reasoning adapter)",
    ),
}

enum class ProviderConnectionState {
    CONNECTED,
    DISCONNECTED,
    AUTH_REQUIRED,
    UNAVAILABLE,
}

enum class CostTier(val labelTr: String, val labelEn: String) {
    FREE_LOCAL("Ücretsiz Yerel", "Free Local"),
    PROVIDER_CREDITS("Sağlayıcı Kredisi", "Provider Credits"),
    EXTERNAL_API_BILLING("Harici API Ücreti", "External API Billing"),
}

enum class NormalizationMode(val label: String, val targetDbOrLufs: Float?) {
    NONE("None (Raw)", null),
    PEAK_MINUS_1("Peak -1.0 dBFS", -1.0f),
    LOUD_STREAM("Streaming -14 LUFS", -14.0f),
    LOUD_CLUB("Club -9 LUFS", -9.0f),
}

data class ProviderStatusInfo(
    val type: AiProviderType,
    val state: ProviderConnectionState,
    val statusDetail: String,
    val estimatedCostNote: String,
    val rateLimitNote: String,
    val deviceCompatible: Boolean = true,
)

data class EngineJobRecord(
    val id: String,
    val title: String,
    val provider: String,
    val status: String, // RUNNING, DONE, CANCELLED, FAILED
    val detail: String = "",
    val timestampMs: Long = System.currentTimeMillis(),
)

enum class ExportFormat(
    val label: String,
    val extension: String,
    val mimeType: String,
    val notes: String,
) {
    WAV_16("WAV 16-bit PCM", "wav", "audio/wav", "Lossless studio master • universal"),
    WAV_24("WAV 24-bit PCM", "wav", "audio/wav", "High-headroom mastering format"),
    FLAC("FLAC Lossless", "flac", "audio/flac", "RFC 9639 lossless stream (verbatim frames)"),
    M4A_AAC("M4A / AAC", "m4a", "audio/mp4", "Hardware-encoded via Android MediaCodec"),
}

enum class ExportTarget(val label: String) {
    FULL_MIX("Full Mixed Master"),
    VOCAL_STEM("Vocal Stems Only"),
    INSTRUMENTAL_STEM("Instrumental Stem"),
}

enum class RightsDeclaration(val label: String, val summary: String) {
    OWN_ORIGINAL("Original / Owned", "You hold rights to distribute and monetize this audio."),
    LICENSED_BEAT("Licensed / Lease", "Used under a producer lease or Creative Commons license."),
    COPYRIGHTED_STUDY("Reference / Study Input", "Analyzed locally without bypassing DRM or granting usage rights."),
}

data class SongSection(
    val label: String,
    val startMs: Long,
    val endMs: Long,
    val energyDb: Float,
    val onsetDensity: Float,
)

data class TrackFxSettings(
    val eqLowDb: Float = 0f,
    val eqMidDb: Float = 0f,
    val eqHighDb: Float = 0f,
    val graphicEqBandsDb: List<Float> = List(7) { 0f },
    val bassEnhance: Float = 0f,
    val subBassMix: Float = 0f,
    val compThresholdDb: Float = -14f,
    val compRatio: Float = 2.5f,
    val compEnabled: Boolean = false,
    val reverbMix: Float = 0f,
    val delayMs: Float = 260f,
    val delayFeedback: Float = 0.28f,
    val delayMix: Float = 0f,
    val chorusMix: Float = 0f,
    val saturationDrive: Float = 0f,
    val stereoWidth: Float = 1.0f,
    val noiseGateDb: Float = -72f,
    val limiterCeilingDb: Float = -0.3f,
    val limiterEnabled: Boolean = true,
)

data class AudioAnalysisReport(
    val bpm: Float,
    val bpmConfidence: Float,
    val musicalKey: String,
    val scale: String,
    val keyConfidence: Float,
    val timeSignature: String,
    val durationMs: Long,
    val peakDb: Float,
    val rmsDb: Float,
    val dynamicRangeDb: Float,
    val sampleRate: Int,
    val channels: Int,
    val onsetTimesMs: List<Long>,
    val beatGridMs: List<Long>,
    val sections: List<SongSection>,
    val pitchContourHz: List<Float>,
    val waveformPeaks: List<Float>,
    val engineVersion: String = "GOAT-DSP v1.2",
)

data class AlignmentPhraseResult(
    val phraseIndex: Int,
    val originalStartMs: Long,
    val nearestBeatMs: Long,
    val offsetBeforeMs: Float,
    val offsetAfterMs: Float,
    val confidence: Float,
)

data class AlignmentReport(
    val originalVocalClipId: Long,
    val alignedVocalClipId: Long,
    val detectedBeatBpm: Float,
    val detectedVocalBpm: Float,
    val appliedStretchRatio: Float,
    val appliedGlobalShiftMs: Long,
    val avgErrorBeforeMs: Float,
    val avgErrorAfterMs: Float,
    val targetKey: String,
    val pitchShiftSemitones: Float,
    val phrases: List<AlignmentPhraseResult>,
    val summary: String,
    val timestampMs: Long = System.currentTimeMillis(),
)

data class VocalBlueprint(
    val title: String,
    val deliveryMode: String,
    val voiceArrangement: String,
    val keyAndTempoGuide: String,
    val melodyContourNotes: List<String>,
    val harmonyAndDoublePlan: String,
    val adlibCues: List<String>,
    val sections: List<VocalSectionBlueprint>,
    val alignmentTips: List<String>,
    val providerUsed: String,
)

data class VocalSectionBlueprint(
    val sectionName: String,
    val bars: String,
    val targetPitchRange: String,
    val rhythmPocket: String,
    val lyrics: String,
)

data class AiMixInsight(
    val summary: String,
    val syncDiagnostics: List<String>,
    val eqAndFxSuggestions: List<String>,
    val arrangementNotes: List<String>,
    val providerUsed: String,
)

data class ExportResult(
    val filePath: String,
    val fileName: String,
    val format: ExportFormat,
    val target: ExportTarget,
    val sampleRate: Int,
    val bitrateKbps: Int?,
    val durationMs: Long,
    val fileSizeBytes: Long,
    val peakAfterLimitDb: Float,
)

data class MeterLevels(
    val leftRms: Float = 0f,
    val rightRms: Float = 0f,
    val peakLeft: Float = 0f,
    val peakRight: Float = 0f,
    val limiterReductionDb: Float = 0f,
    val isClipping: Boolean = false,
)

sealed interface AiTaskState<out T> {
    data object Idle : AiTaskState<Nothing>
    data class Loading(val status: String) : AiTaskState<Nothing>
    data class Streaming(val partialText: String) : AiTaskState<Nothing>
    data class Success<T>(val data: T) : AiTaskState<T>
    data class Error(val message: String) : AiTaskState<Nothing>
}

enum class DawEditorMode(val labelTr: String, val labelEn: String) {
    PIANO_ROLL("Piano Roll", "Piano Roll"),
    AUTOMATION("Otomasyon", "Automation"),
    WAVE_EDITOR("Dalga Editör", "Wave Editor"),
    MIXER("Mikser", "Mixer"),
}

enum class DawPortraitPanel(val labelTr: String, val labelEn: String) {
    PLAYLIST("Playlist", "Playlist"),
    MIXER("Mikser", "Mixer"),
    RACK("Rack", "Rack"),
    PIANO_ROLL("Piano Roll", "Piano Roll"),
    PADS("Tuş & Pad", "Keys & Pads"),
}

enum class AutomationParam(val key: String, val labelTr: String, val labelEn: String) {
    VOLUME("VOLUME", "Ses (Volume)", "Volume"),
    PAN("PAN", "Pan (L/R)", "Pan (L/R)"),
    REVERB("REVERB", "Reverb Mix", "Reverb Mix"),
    BASS("BASS", "Bas Güçlendirme", "Bass Enhance"),
}

data class RegionComplianceProfile(
    val countryCode: String,
    val countryName: String,
    val localEditingAllowed: Boolean = true,
    val providerNotes: Map<AiProviderType, String> = emptyMap(),
)

