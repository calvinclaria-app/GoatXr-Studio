package com.example.ai

import android.util.Log
import com.example.domain.AiMixInsight
import com.example.domain.AiProviderType
import com.example.domain.AlignmentReport
import com.example.domain.AudioAnalysisReport
import com.example.domain.VocalBlueprint
import com.example.domain.VocalDeliveryStyle
import com.example.domain.VocalSectionBlueprint
import com.example.domain.VocalVoiceMode
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private const val TAG = "GoatAiProviders"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

interface MusicAiProvider {
    val type: AiProviderType
    suspend fun analyzeMixAndSync(
        beatReport: AudioAnalysisReport,
        alignmentReport: AlignmentReport?,
        genre: String,
    ): AiMixInsight

    suspend fun generateVocalBlueprint(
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
        onStreamChunk: (String) -> Unit = {},
    ): VocalBlueprint

    suspend fun suggestModelImprovements(
        activeVersion: String,
        avgBeforeMs: Float,
        avgAfterMs: Float,
        recentLogs: List<String>,
    ): String
}

class GeminiAiLogicProvider : MusicAiProvider {
    override val type: AiProviderType = AiProviderType.GEMINI_AI_LOGIC

    private val mixInsightSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "Executive studio assessment of the track's tempo, key, dynamics, and vocal sync."),
            "syncDiagnostics" to Schema.array(items = Schema.string(), description = "Specific timing/alignment observations and correction tips."),
            "eqAndFxSuggestions" to Schema.array(items = Schema.string(), description = "Actionable EQ, compression, reverb, delay, and limiter settings."),
            "arrangementNotes" to Schema.array(items = Schema.string(), description = "Section-by-section arrangement notes for intro/verse/chorus/outro."),
        )
    )

    private val vocalBlueprintSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Working song title."),
            "deliveryMode" to Schema.string(description = "Confirmed vocal delivery style (must enforce melodic singing when requested, never spoken word)."),
            "voiceArrangement" to Schema.string(description = "How male/female/layered voices should be arranged."),
            "keyAndTempoGuide" to Schema.string(description = "Scale notes, BPM pocket, and phrasing guidance."),
            "melodyContourNotes" to Schema.array(items = Schema.string(), description = "Note-interval contour cues for sung phrases."),
            "harmonyAndDoublePlan" to Schema.string(description = "Backing harmonies, 3rd/5th voicings, and double-tracking placement."),
            "adlibCues" to Schema.array(items = Schema.string(), description = "Timed ad-lib cues with pan/reverb hints."),
            "sections" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "sectionName" to Schema.string(),
                        "bars" to Schema.string(),
                        "targetPitchRange" to Schema.string(),
                        "rhythmPocket" to Schema.string(),
                        "lyrics" to Schema.string(description = "Structured singable or rhythmic lyrics formatted in clear bar lines."),
                    )
                )
            ),
            "alignmentTips" to Schema.array(items = Schema.string(), description = "Tips to lock recorded vocals to the beat grid."),
        )
    )

    private fun studioSystemInstruction() = content {
        text(
            "You are GOAT Studio's principal mixing engineer, vocal producer, and DSP advisor. " +
                "Be concise, technically accurate, and actionable. " +
                "When the user requests melodic singing, ALWAYS design singable legato melodies with pitch contour cues — never spoken-word or poetry delivery. " +
                "Never claim copyright clearance or encourage bypassing DRM/Content ID."
        )
    }

    private val primaryTextModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            systemInstruction = studioSystemInstruction(),
            generationConfig = generationConfig {
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            }
        )
    }

    private val fallbackTextModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            systemInstruction = studioSystemInstruction(),
            generationConfig = generationConfig {
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            }
        )
    }

    private fun jsonModel(modelName: String, level: ThinkingLevel, schema: Schema): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = studioSystemInstruction(),
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private val primaryMixModel by lazy { jsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, mixInsightSchema) }
    private val fallbackMixModel by lazy { jsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, mixInsightSchema) }
    private val primaryVocalModel by lazy { jsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, vocalBlueprintSchema) }
    private val fallbackVocalModel by lazy { jsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, vocalBlueprintSchema) }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary Gemini model timed out after ${PRIMARY_TIMEOUT_MS}ms; switching to fallback.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary Gemini model hit transient error; switching to fallback.", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    override suspend fun analyzeMixAndSync(
        beatReport: AudioAnalysisReport,
        alignmentReport: AlignmentReport?,
        genre: String,
    ): AiMixInsight {
        val sectionsText = beatReport.sections.joinToString("; ") {
            "${it.label} (${it.startMs / 1000}s-${it.endMs / 1000}s, ${"%.1f".format(it.energyDb)} dBFS, ${"%.1f".format(it.onsetDensity)} onsets/s)"
        }
        val alignText = alignmentReport?.let {
            "Vocal Alignment: beat ${it.detectedBeatBpm} BPM vs vocal ${it.detectedVocalBpm} BPM, stretch ${"%.2f".format(it.appliedStretchRatio)}x, shift ${it.appliedGlobalShiftMs}ms, avg error ${"%.1f".format(it.avgErrorBeforeMs)}ms -> ${"%.1f".format(it.avgErrorAfterMs)}ms."
        } ?: "No vocal alignment run yet."

        val prompt = """
            Analyze these real DSP audio metrics for a $genre track in GOAT Studio:
            - Tempo: ${"%.1f".format(beatReport.bpm)} BPM (confidence ${(beatReport.bpmConfidence * 100).toInt()}%)
            - Key & Scale: ${beatReport.musicalKey} ${beatReport.scale} (confidence ${(beatReport.keyConfidence * 100).toInt()}%)
            - Time Signature: ${beatReport.timeSignature}
            - Peak: ${"%.1f".format(beatReport.peakDb)} dBFS | RMS: ${"%.1f".format(beatReport.rmsDb)} dBFS | Dynamic Range: ${"%.1f".format(beatReport.dynamicRangeDb)} dB
            - Duration: ${beatReport.durationMs / 1000.0}s | Detected Onsets: ${beatReport.onsetTimesMs.size}
            - Sections: $sectionsText
            - $alignText
            Provide concrete mixing, EQ, compression, vocal alignment, and arrangement recommendations.
        """.trimIndent()

        val rawJson = runWithFallback(primaryMixModel, fallbackMixModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString()
        }
        if (rawJson.isBlank()) throw IllegalStateException("Gemini returned an empty analysis response.")
        return parseMixInsightJson(rawJson, "Gemini (Firebase AI Logic)")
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
        val strictDeliveryNote = if (delivery == VocalDeliveryStyle.MELODIC_SINGING || delivery == VocalDeliveryStyle.RNB_SOUL || delivery == VocalDeliveryStyle.POP_HOOK || delivery == VocalDeliveryStyle.EDM_DANCE) {
            "CRITICAL: Deliver genuine melodic singing with clear vowel sustain, melody contour intervals, and musical bar phrasing. Do NOT write spoken-word or poetry."
        } else {
            "Deliver tight rhythmic rap cadences locked to 16th-note subdivisions."
        }
        val prompt = """
            Build a production-ready AI Vocal Studio blueprint in GOAT Studio:
            - Song Concept / Theme: $concept
            - Genre: $genre
            - Target Tempo: ${"%.1f".format(bpm)} BPM | Key: $musicalKey $scale
            - Voice Arrangement: ${voiceMode.label}
            - Delivery Style: ${delivery.label} (${delivery.guidance})
            - Layers: Harmonies=$enableHarmonies, Double Tracking=$enableDoubles, Ad-Libs=$enableAdlibs
            $strictDeliveryNote
            Include Intro/Verse/Chorus sections with exact pitch ranges, rhythm pocket notes, and singable lyrics aligned to bars.
        """.trimIndent()

        val rawJson = runWithFallback(primaryVocalModel, fallbackVocalModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text.orEmpty()
                if (delta.isNotEmpty()) {
                    buf.append(delta)
                    onStreamChunk(buf.toString())
                }
            }
            buf.toString()
        }
        if (rawJson.isBlank()) throw IllegalStateException("Gemini returned an empty vocal blueprint.")
        return parseVocalBlueprintJson(rawJson, "Gemini (Firebase AI Logic)")
    }

    override suspend fun suggestModelImprovements(
        activeVersion: String,
        avgBeforeMs: Float,
        avgAfterMs: Float,
        recentLogs: List<String>,
    ): String {
        val prompt = """
            Review these real alignment benchmark & evaluation metrics from GOAT Studio Model Lab:
            - Active Aligner Version: $activeVersion
            - Average Onset Error Before Alignment: ${"%.1f".format(avgBeforeMs)} ms
            - Average Onset Error After Alignment: ${"%.1f".format(avgAfterMs)} ms
            - Recent Evaluation Logs:
            ${if (recentLogs.isEmpty()) "None logged yet." else recentLogs.take(12).joinToString("\n") { "- $it" }}

            Propose 3 concrete, measurable, reversible DSP or alignment model improvements with validation criteria.
            Do NOT claim models should auto-deploy silently. Keep under 200 words.
        """.trimIndent()

        val text = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString()
        }
        if (text.isBlank()) throw IllegalStateException("Gemini returned an empty Model Lab recommendation.")
        return text
    }
}

class OpenAiCompatibleProvider(
    private val apiKey: String,
    private val modelName: String = "gpt-4o-mini",
    private val baseUrl: String = "https://api.openai.com/v1/chat/completions",
) : MusicAiProvider {
    override val type: AiProviderType = AiProviderType.OPENAI_COMPATIBLE

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    private suspend fun callChat(systemPrompt: String, userPrompt: String, jsonMode: Boolean): String =
        withContext(Dispatchers.IO) {
            if (apiKey.isBlank()) {
                throw IllegalStateException("Enter your own OpenAI API key in Settings to use this adapter, or switch to Google Gemini (no key required) or Local DSP.")
            }
            val payload = JSONObject().apply {
                put("model", modelName)
                put("messages", JSONArray().apply {
                    put(JSONObject().put("role", "system").put("content", systemPrompt))
                    put(JSONObject().put("role", "user").put("content", userPrompt))
                })
                if (jsonMode) {
                    put("response_format", JSONObject().put("type", "json_object"))
                }
            }
            val req = Request.Builder()
                .url(baseUrl)
                .header("Authorization", "Bearer $apiKey")
                .header("Content-Type", "application/json")
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()

            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("OpenAI API returned HTTP ${resp.code}: ${body.take(180)}")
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
        val raw = callChat(
            "Return valid JSON with keys: summary (string), syncDiagnostics (string[]), eqAndFxSuggestions (string[]), arrangementNotes (string[]).",
            "Analyze this $genre track: ${beatReport.bpm} BPM, ${beatReport.musicalKey} ${beatReport.scale}, Peak ${beatReport.peakDb}dB, RMS ${beatReport.rmsDb}dB, ${beatReport.onsetTimesMs.size} onsets. Align: ${alignmentReport?.summary ?: "none"}.",
            jsonMode = true,
        )
        return parseMixInsightJson(raw, "OpenAI ($modelName)")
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
        val raw = callChat(
            "Return valid JSON with keys: title, deliveryMode, voiceArrangement, keyAndTempoGuide, melodyContourNotes (string[]), harmonyAndDoublePlan, adlibCues (string[]), sections (array of {sectionName,bars,targetPitchRange,rhythmPocket,lyrics}), alignmentTips (string[]). Always prefer sung melodies over spoken word when melodic singing is requested.",
            "Concept: $concept. Genre: $genre. $bpm BPM in $musicalKey $scale. Voice: ${voiceMode.label}. Delivery: ${delivery.label}. Harmonies=$enableHarmonies Doubles=$enableDoubles Adlibs=$enableAdlibs.",
            jsonMode = true,
        )
        return parseVocalBlueprintJson(raw, "OpenAI ($modelName)")
    }

    override suspend fun suggestModelImprovements(
        activeVersion: String,
        avgBeforeMs: Float,
        avgAfterMs: Float,
        recentLogs: List<String>,
    ): String = callChat(
        "You are a music DSP research lead. Propose concise, measurable, reversible improvements.",
        "Version $activeVersion: alignment error ${avgBeforeMs}ms -> ${avgAfterMs}ms. Logs: ${recentLogs.joinToString("; ")}",
        jsonMode = false,
    )
}

/**
 * 100% offline DSP-derived studio advisor — guarantees core workflows work
 * transparently with zero network connectivity, zero API cost, and zero fake AI claims.
 */
class LocalDspInsightProvider : MusicAiProvider {
    override val type: AiProviderType = AiProviderType.LOCAL_DSP_ONLY

    override suspend fun analyzeMixAndSync(
        beatReport: AudioAnalysisReport,
        alignmentReport: AlignmentReport?,
        genre: String,
    ): AiMixInsight {
        val syncNotes = buildList {
            if (alignmentReport != null) {
                add("Detected drift reduced from ${"%.1f".format(alignmentReport.avgErrorBeforeMs)} ms to ${"%.1f".format(alignmentReport.avgErrorAfterMs)} ms.")
                add("Applied ${"%.2f".format(alignmentReport.appliedStretchRatio)}x tempo lock and ${alignmentReport.appliedGlobalShiftMs} ms global shift.")
            } else {
                add("Import or record a vocal track to run automatic transient-to-grid synchronization.")
            }
            if (beatReport.bpmConfidence < 0.55f) {
                add("Moderate BPM confidence (${(beatReport.bpmConfidence * 100).toInt()}%) — verify half-time/double-time in the DAW.")
            }
        }
        val eqNotes = buildList {
            if (beatReport.peakDb > -0.5f) {
                add("Peak level is ${"%.1f".format(beatReport.peakDb)} dBFS — engage Master Limiter at -1.0 dBFS ceiling for clean headroom.")
            } else {
                add("Healthy master peak at ${"%.1f".format(beatReport.peakDb)} dBFS with ${"%.1f".format(beatReport.dynamicRangeDb)} dB dynamic range.")
            }
            add("Apply a gentle -2.0 dB mid dip on the beat track around vocal presence to carve room for lead vocals.")
            add("Use Compressor (Threshold -14 dB, Ratio 3:1) and subtle Reverb (15–22%) on Lead Vocal.")
        }
        val arrNotes = beatReport.sections.map {
            "${it.label}: ${it.startMs / 1000}s–${it.endMs / 1000}s • ${"%.1f".format(it.energyDb)} dBFS (${"%.1f".format(it.onsetDensity)} transients/s)"
        }
        return AiMixInsight(
            summary = "Offline DSP analysis completed for $genre track: ${"%.1f".format(beatReport.bpm)} BPM in ${beatReport.musicalKey} ${beatReport.scale} (${beatReport.timeSignature}), ${beatReport.onsetTimesMs.size} detected transients.",
            syncDiagnostics = syncNotes,
            eqAndFxSuggestions = eqNotes,
            arrangementNotes = arrNotes,
            providerUsed = "Local DSP Engine (Offline)",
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
        return VocalBlueprint(
            title = concept.ifBlank { "Untitled $genre Session" }.take(36),
            deliveryMode = "${delivery.label} (Local Guide Template — select Gemini for full AI songwriting)",
            voiceArrangement = voiceMode.label,
            keyAndTempoGuide = "${"%.1f".format(bpm)} BPM • $musicalKey $scale • 4/4 grid",
            melodyContourNotes = listOf(
                "Anchor chorus downbeat on tonic ($musicalKey) for instant resolution.",
                "Step up a minor/major third on bar 2 pickup for lift.",
                "Keep verses narrower in range; open chorus a 5th higher.",
            ),
            harmonyAndDoublePlan = buildString {
                append(if (enableDoubles) "Hard-pan double tracks ±40% L/R at -6 dB. " else "Single centered lead vocal. ")
                append(if (enableHarmonies) "Add 3rd & 5th harmony stack in $musicalKey $scale on chorus hooks." else "No harmony stack enabled.")
            },
            adlibCues = if (enableAdlibs) listOf("Bar 4 beat 4: echo ad-lib (280ms delay)", "Chorus pickup: subtle breath lift") else listOf("Ad-libs disabled"),
            sections = listOf(
                VocalSectionBlueprint("Verse Guide", "Bars 1–4", "Mid register", "Steady pocket locked to beat grid", "[Offline blueprint] Record or import your verse take to auto-align with ${"%.1f".format(bpm)} BPM."),
                VocalSectionBlueprint("Chorus Hook Guide", "Bars 5–8", "Upper register", "Legato sustained phrases on downbeats", "[Offline blueprint] Switch active AI provider to Google Gemini in Settings for live melody & lyric generation."),
            ),
            alignmentTips = listOf(
                "Use Automatic Vocal-Beat Alignment after recording to snap phrase onsets onto the $bpm BPM grid.",
                "Original vocal recordings remain untouched and preserved non-destructively.",
            ),
            providerUsed = "Local DSP Guide (Offline)",
        )
    }

    override suspend fun suggestModelImprovements(
        activeVersion: String,
        avgBeforeMs: Float,
        avgAfterMs: Float,
        recentLogs: List<String>,
    ): String {
        val reduction = (avgBeforeMs - avgAfterMs).coerceAtLeast(0f)
        return "Local DSP Diagnostic ($activeVersion): Latest benchmark reduced average onset error by ${"%.1f".format(reduction)} ms " +
            "(${"%.1f".format(avgBeforeMs)} ms → ${"%.1f".format(avgAfterMs)} ms). " +
            "Switch to Google Gemini in Settings for AI-assisted improvement proposals based on your evaluation logs."
    }
}

object SunoPromptBridge {
    fun buildAuthorizedExportPrompt(
        concept: String,
        genre: String,
        bpm: Float,
        musicalKey: String,
        scale: String,
        voiceMode: VocalVoiceMode,
        delivery: VocalDeliveryStyle,
    ): String = buildString {
        appendLine("Style: $genre, ${voiceMode.label} vocals, ${delivery.label}")
        appendLine("Tempo: ${"%.0f".format(bpm)} BPM | Key: $musicalKey $scale | Time: 4/4")
        appendLine("Production: Studio-dry vocal stems suitable for multitrack mixing & alignment")
        appendLine("Concept: $concept")
        if (delivery != VocalDeliveryStyle.RAP_RHYTHMIC) {
            appendLine("Delivery note: Melodic singing with sustained pitches, avoid spoken-word.")
        }
    }
}

private fun parseMixInsightJson(raw: String, providerLabel: String): AiMixInsight {
    val obj = JSONObject(raw)
    return AiMixInsight(
        summary = obj.optString("summary", "Analysis ready."),
        syncDiagnostics = obj.optJSONArray("syncDiagnostics").toStringList(),
        eqAndFxSuggestions = obj.optJSONArray("eqAndFxSuggestions").toStringList(),
        arrangementNotes = obj.optJSONArray("arrangementNotes").toStringList(),
        providerUsed = providerLabel,
    )
}

private fun parseVocalBlueprintJson(raw: String, providerLabel: String): VocalBlueprint {
    val obj = JSONObject(raw)
    val sectionsArr = obj.optJSONArray("sections") ?: JSONArray()
    val sections = (0 until sectionsArr.length()).mapNotNull { i ->
        val s = sectionsArr.optJSONObject(i) ?: return@mapNotNull null
        VocalSectionBlueprint(
            sectionName = s.optString("sectionName", "Section ${i + 1}"),
            bars = s.optString("bars", "4 bars"),
            targetPitchRange = s.optString("targetPitchRange", "Mid"),
            rhythmPocket = s.optString("rhythmPocket", "On grid"),
            lyrics = s.optString("lyrics", ""),
        )
    }
    return VocalBlueprint(
        title = obj.optString("title", "Vocal Blueprint"),
        deliveryMode = obj.optString("deliveryMode", "Melodic Singing"),
        voiceArrangement = obj.optString("voiceArrangement", "Lead"),
        keyAndTempoGuide = obj.optString("keyAndTempoGuide", ""),
        melodyContourNotes = obj.optJSONArray("melodyContourNotes").toStringList(),
        harmonyAndDoublePlan = obj.optString("harmonyAndDoublePlan", ""),
        adlibCues = obj.optJSONArray("adlibCues").toStringList(),
        sections = sections,
        alignmentTips = obj.optJSONArray("alignmentTips").toStringList(),
        providerUsed = providerLabel,
    )
}

private fun JSONArray?.toStringList(): List<String> {
    if (this == null) return emptyList()
    return (0 until length()).mapNotNull { optString(it).takeIf { s -> s.isNotBlank() } }
}
