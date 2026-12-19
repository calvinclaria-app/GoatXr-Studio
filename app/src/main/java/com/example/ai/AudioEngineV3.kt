package com.example.ai

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import com.example.domain.AiMixInsight
import com.example.domain.AiProviderType
import com.example.domain.AlignmentReport
import com.example.domain.AudioAnalysisReport
import com.example.domain.ProviderConnectionState
import com.example.domain.ProviderStatusInfo
import com.example.domain.VocalBlueprint
import com.example.domain.VocalDeliveryStyle
import com.example.domain.VocalVoiceMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class ProviderCredentials(
    val openAiApiKey: String = "",
    val openAiModel: String = "gpt-4o-mini",
    val sunoMcpToken: String = "",
    val aceMusicApiKey: String = "",
    val aceMusicEndpoint: String = "https://api.acemusic.ai/v1/generate",
    val externalModelBEndpoint: String = "",
    val externalModelBApiKey: String = "",
    val externalModelBName: String = "custom-music-v1",
)

data class DeviceCompatibilityReport(
    val cpuCores: Int,
    val totalRamMb: Long,
    val sdkInt: Int,
    val localDspSupported: Boolean,
    val neuralWeightsPresent: Boolean,
    val summary: String,
)

/**
 * GOAT Audio Engine V3: Independent ACE Music & Custom External REST adapters,
 * device compatibility checker, provider registry, and real status resolver.
 */
object AudioEngineV3Registry {

    fun checkDeviceCompatibility(context: Context?): DeviceCompatibilityReport {
        val cores = Runtime.getRuntime().availableProcessors()
        val ramMb = if (context != null) {
            runCatching {
                val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
                val info = ActivityManager.MemoryInfo()
                am.getMemoryInfo(info)
                info.totalMem / (1024L * 1024L)
            }.getOrDefault(Runtime.getRuntime().maxMemory() / (1024L * 1024L))
        } else {
            Runtime.getRuntime().maxMemory() / (1024L * 1024L)
        }
        val sdk = Build.VERSION.SDK_INT
        val dspOk = cores >= 2 && ramMb >= 1024L
        return DeviceCompatibilityReport(
            cpuCores = cores,
            totalRamMb = ramMb,
            sdkInt = sdk,
            localDspSupported = dspOk,
            neuralWeightsPresent = false,
            summary = "$cores CPU cores • ${ramMb} MB RAM • API $sdk • Local DSP: ${if (dspOk) "Ready" else "Limited"}",
        )
    }

    fun evaluateStatuses(
        context: Context?,
        creds: ProviderCredentials,
    ): List<ProviderStatusInfo> {
        val hw = checkDeviceCompatibility(context)
        return listOf(
            ProviderStatusInfo(
                type = AiProviderType.LOCAL_DSP_ONLY,
                state = if (hw.localDspSupported) ProviderConnectionState.CONNECTED else ProviderConnectionState.UNAVAILABLE,
                statusDetail = hw.summary,
                estimatedCostNote = "₺0.00 / $0.00 — 100% on-device DSP",
                rateLimitNote = "Unlimited (hardware bound)",
                deviceCompatible = hw.localDspSupported,
            ),
            ProviderStatusInfo(
                type = AiProviderType.GEMINI_AI_LOGIC,
                state = ProviderConnectionState.CONNECTED,
                statusDetail = "Firebase AI Logic + App Check active (no API key needed)",
                estimatedCostNote = "Free-tier quota / Firebase project billing",
                rateLimitNote = "Managed by Firebase AI Logic quotas",
            ),
            ProviderStatusInfo(
                type = AiProviderType.OPENAI_COMPATIBLE,
                state = if (creds.openAiApiKey.isNotBlank()) ProviderConnectionState.CONNECTED else ProviderConnectionState.AUTH_REQUIRED,
                statusDetail = if (creds.openAiApiKey.isNotBlank()) "Key configured (${creds.openAiModel})" else "API key required (ChatGPT Plus ≠ API billing)",
                estimatedCostNote = "Est. ~$0.002–$0.03 per blueprint (your OpenAI billing)",
                rateLimitNote = "Per your OpenAI org tier",
            ),
            ProviderStatusInfo(
                type = AiProviderType.SUNO_WORKFLOW,
                state = if (creds.sunoMcpToken.isNotBlank()) ProviderConnectionState.CONNECTED else ProviderConnectionState.AUTH_REQUIRED,
                statusDetail = if (creds.sunoMcpToken.isNotBlank()) "Official MCP token stored locally (https://api.suno.com/mcp)" else "Authorized Suno MCP token required (prompt export still free)",
                estimatedCostNote = "Uses your Suno account credits",
                rateLimitNote = "Per your Suno plan permissions",
            ),
            ProviderStatusInfo(
                type = AiProviderType.ACE_MUSIC,
                state = if (creds.aceMusicApiKey.isNotBlank()) ProviderConnectionState.CONNECTED else ProviderConnectionState.AUTH_REQUIRED,
                statusDetail = if (creds.aceMusicApiKey.isNotBlank()) "API key configured (acemusic.ai/api-docs)" else "API key required from ACE Music docs",
                estimatedCostNote = "Est. external per-track billing via ACE Music",
                rateLimitNote = "Per ACE Music API tier",
            ),
            ProviderStatusInfo(
                type = AiProviderType.LOCAL_MODEL_A,
                state = ProviderConnectionState.UNAVAILABLE,
                statusDetail = "Optional local neural weights slot (no external weights bundled in APK)",
                estimatedCostNote = "₺0.00 / $0.00 once local model is installed",
                rateLimitNote = "Device CPU/NPU bound",
                deviceCompatible = hw.localDspSupported,
            ),
            ProviderStatusInfo(
                type = AiProviderType.EXTERNAL_MODEL_B,
                state = when {
                    creds.externalModelBEndpoint.isNotBlank() && creds.externalModelBApiKey.isNotBlank() -> ProviderConnectionState.CONNECTED
                    else -> ProviderConnectionState.DISCONNECTED
                },
                statusDetail = if (creds.externalModelBEndpoint.isNotBlank()) creds.externalModelBEndpoint else "Configure documented OpenAI-compatible endpoint & key",
                estimatedCostNote = "External provider billing (check vendor docs)",
                rateLimitNote = "Defined by configured vendor",
            ),
        )
    }

    /**
     * Validates structured outputs from any AI provider so broken/empty payloads
     * never silently masquerade as successful generation.
     */
    fun validateBlueprint(bp: VocalBlueprint): VocalBlueprint {
        require(bp.title.isNotBlank()) { "Provider returned a vocal blueprint with an empty title." }
        require(bp.sections.isNotEmpty()) { "Provider returned a vocal blueprint with no song sections." }
        return bp
    }

    fun validateMixInsight(insight: AiMixInsight): AiMixInsight {
        require(insight.summary.isNotBlank()) { "Provider returned an empty mix analysis summary." }
        return insight
    }
}

class AceMusicProvider(
    private val apiKey: String,
    private val endpoint: String = "https://api.acemusic.ai/v1/generate",
) : MusicAiProvider {
    override val type: AiProviderType = AiProviderType.ACE_MUSIC

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    override suspend fun analyzeMixAndSync(
        beatReport: AudioAnalysisReport,
        alignmentReport: AlignmentReport?,
        genre: String,
    ): AiMixInsight = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            throw IllegalStateException("ACE Music API key is not configured. Open AI Models → Provider Manager to add your documented API key.")
        }
        throw IllegalStateException(
            "ACE Music endpoint ($endpoint) is reserved for audio generation per https://acemusic.ai/api-docs/. " +
                "Switch to Google Gemini, OpenAI, or Local AI for mix/sync analysis."
        )
    }

    override suspend fun generateVocalBlueprint(
        concept: String,
        genre: String,
        voiceMode: VocalVoiceMode,
        delivery: VocalDeliveryStyle,
        bpm: Float,
        musicalKey: String,
        scale: String,
        enableHarmonies: Boolean,
        enableDoubles: Boolean,
        enableAdlibs: Boolean,
        onStreamChunk: (String) -> Unit,
    ): VocalBlueprint = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            throw IllegalStateException("ACE Music API key required. Configure it in AI Models → Provider Manager.")
        }
        val payload = JSONObject().apply {
            put("prompt", "$genre, ${voiceMode.label}, ${delivery.label}, ${bpm.toInt()} BPM, $musicalKey $scale. $concept")
            put("harmonies", enableHarmonies)
            put("doubles", enableDoubles)
            put("adlibs", enableAdlibs)
        }
        val req = Request.Builder()
            .url(endpoint)
            .header("Authorization", "Bearer $apiKey")
            .header("Content-Type", "application/json")
            .post(payload.toString().toRequestBody("application/json".toMediaType()))
            .build()

        client.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("ACE Music API HTTP ${resp.code}: ${body.take(180)}")
            }
            throw IllegalStateException("ACE Music response received (HTTP ${resp.code}). Check https://acemusic.ai/api-docs/ for audio asset download mapping: ${body.take(140)}")
        }
    }

    override suspend fun suggestModelImprovements(
        activeVersion: String,
        avgBeforeMs: Float,
        avgAfterMs: Float,
        recentLogs: List<String>,
    ): String {
        if (apiKey.isBlank()) {
            throw IllegalStateException("ACE Music API key is missing. Configure it in Provider Manager or switch to Google Gemini / Local AI.")
        }
        throw IllegalStateException("ACE Music API is for generation, not Model Lab diagnostics. Use Google Gemini, OpenAI, or Local AI.")
    }
}

class CustomExternalAdapter(
    private val creds: ProviderCredentials,
) : MusicAiProvider {
    override val type: AiProviderType = AiProviderType.EXTERNAL_MODEL_B

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    private suspend fun callCompatibleChat(systemPrompt: String, userPrompt: String): String =
        withContext(Dispatchers.IO) {
            if (creds.externalModelBEndpoint.isBlank() || creds.externalModelBApiKey.isBlank()) {
                throw IllegalStateException("Configure both endpoint URL and API key for Model B in AI Models → Provider Manager.")
            }
            val payload = JSONObject().apply {
                put("model", creds.externalModelBName.ifBlank { "custom-music-v1" })
                put("messages", JSONArray().apply {
                    put(JSONObject().put("role", "system").put("content", systemPrompt))
                    put(JSONObject().put("role", "user").put("content", userPrompt))
                })
            }
            val req = Request.Builder()
                .url(creds.externalModelBEndpoint)
                .header("Authorization", "Bearer ${creds.externalModelBApiKey}")
                .header("Content-Type", "application/json")
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()

            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Model B HTTP ${resp.code}: ${body.take(180)}")
                }
                val json = JSONObject(body)
                json.getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content")
            }
        }

    override suspend fun analyzeMixAndSync(
        beatReport: AudioAnalysisReport,
        alignmentReport: AlignmentReport?,
        genre: String,
    ): AiMixInsight {
        val text = callCompatibleChat(
            "You are a concise mixing engineer.",
            "Analyze $genre track: ${beatReport.bpm} BPM, ${beatReport.musicalKey} ${beatReport.scale}, Peak ${beatReport.peakDb} dBFS.",
        )
        return AiMixInsight(
            summary = text.take(600),
            syncDiagnostics = emptyList(),
            eqAndFxSuggestions = emptyList(),
            arrangementNotes = emptyList(),
            providerUsed = "Model B (${creds.externalModelBName})",
        )
    }

    override suspend fun generateVocalBlueprint(
        concept: String,
        genre: String,
        voiceMode: VocalVoiceMode,
        delivery: VocalDeliveryStyle,
        bpm: Float,
        musicalKey: String,
        scale: String,
        enableHarmonies: Boolean,
        enableDoubles: Boolean,
        enableAdlibs: Boolean,
        onStreamChunk: (String) -> Unit,
    ): VocalBlueprint {
        val text = callCompatibleChat(
            "You are a vocal producer. Never produce spoken-word when melodic singing is requested.",
            "Write a short $genre vocal blueprint for $concept at $bpm BPM in $musicalKey $scale (${voiceMode.label}, ${delivery.label}).",
        )
        return VocalBlueprint(
            title = concept.ifBlank { "Custom Session" }.take(36),
            deliveryMode = delivery.label,
            voiceArrangement = voiceMode.label,
            keyAndTempoGuide = "${"%.1f".format(bpm)} BPM • $musicalKey $scale",
            melodyContourNotes = emptyList(),
            harmonyAndDoublePlan = "Harmonies=$enableHarmonies, Doubles=$enableDoubles",
            adlibCues = emptyList(),
            sections = listOf(com.example.domain.VocalSectionBlueprint("Arrangement", "Full", "Mid", "On grid", text)),
            alignmentTips = listOf("Use Auto-Align after recording."),
            providerUsed = "Model B (${creds.externalModelBName})",
        )
    }

    override suspend fun suggestModelImprovements(
        activeVersion: String,
        avgBeforeMs: Float,
        avgAfterMs: Float,
        recentLogs: List<String>,
    ): String = callCompatibleChat(
        "Suggest 3 measurable DSP improvements.",
        "Version $activeVersion: ${avgBeforeMs}ms -> ${avgAfterMs}ms. Logs: ${recentLogs.joinToString("; ")}",
    )
}
