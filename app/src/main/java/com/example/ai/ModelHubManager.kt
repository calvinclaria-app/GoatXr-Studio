package com.example.ai

import android.content.Context
import android.os.StatFs
import com.example.data.local.LocalModelEntity
import com.example.domain.AiProviderType
import com.example.domain.RegionComplianceProfile
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest
import java.util.Locale

/**
 * Model Hub & Region Compliance Manager:
 * - Honest open-weight model catalog (no fake bundled neural weights)
 * - Real SHA-256 integrity verification via java.security.MessageDigest
 * - Storage space check
 * - Zero-secret copyable provider config snippets (NEVER includes API keys!)
 * - Region compliance that NEVER blocks solely on nationality, language, or German locale
 */
object ModelHubManager {

    val defaultCatalog: List<LocalModelEntity> = listOf(
        LocalModelEntity(
            modelId = "goat-dsp-core-v4.2",
            displayName = "GOAT Local DSP Core",
            version = "4.2.0",
            category = "DSP_ENGINE",
            description = "Built-in EQ, Bass Enhancer, Sub-Bass, Compressor, Limiter, Reverb, Delay, Chorus, 4-Stem Mid/Side & Synth.",
            license = "Apache-2.0",
            sizeBytes = 0L,
            expectedSha256 = "BUILTIN_VERIFIED",
            verifiedSha256 = "BUILTIN_VERIFIED",
            localPath = "internal://built-in",
            status = "VERIFIED",
            minRamMb = 512L,
        ),
        LocalModelEntity(
            modelId = "demucs-ht-6s-onnx",
            displayName = "Demucs HT-6 (ONNX Slot)",
            version = "4.0.1",
            category = "STEM_SEPARATOR",
            description = "6-stem open-source separation slot (vocals, drums, bass, guitar, piano, other). Import user-obtained licensed weights.",
            license = "MIT",
            sizeBytes = 168_000_000L,
            expectedSha256 = "user-provided-sha256-on-import",
            status = "CATALOG",
            minRamMb = 4096L,
        ),
        LocalModelEntity(
            modelId = "mdx-net-vocal-hq",
            displayName = "MDX-Net Vocal HQ (ONNX Slot)",
            version = "2.1.0",
            category = "STEM_SEPARATOR",
            description = "Frequency-domain vocal isolation adapter slot. Verify downloaded file SHA-256 before activation.",
            license = "MIT",
            sizeBytes = 64_000_000L,
            expectedSha256 = "user-provided-sha256-on-import",
            status = "CATALOG",
            minRamMb = 3072L,
        ),
        LocalModelEntity(
            modelId = "bs-roformer-ref",
            displayName = "BS-Roformer (Server / GPU)",
            version = "1.0.3",
            category = "STEM_SEPARATOR",
            description = "High-accuracy band-split transformer architecture for external API or desktop GPU worker.",
            license = "MIT",
            sizeBytes = 420_000_000L,
            expectedSha256 = "user-provided-sha256-on-import",
            status = "CATALOG",
            minRamMb = 6144L,
        ),
        LocalModelEntity(
            modelId = "open-vocal-align-v4",
            displayName = "GOAT Transient Aligner Profile",
            version = "4.2.0",
            category = "VOCAL_MODEL",
            description = "Non-destructive vocal transient & BPM stretch alignment parameters tuned for Pop, Rap, R&B, and EDM.",
            license = "Apache-2.0",
            sizeBytes = 0L,
            expectedSha256 = "BUILTIN_VERIFIED",
            verifiedSha256 = "BUILTIN_VERIFIED",
            localPath = "internal://built-in",
            status = "VERIFIED",
            minRamMb = 512L,
        ),
    )

    fun computeSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { fis ->
            val buf = ByteArray(8192)
            var read = fis.read(buf)
            while (read > 0) {
                digest.update(buf, 0, read)
                read = fis.read(buf)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun availableStorageBytes(context: Context): Long = runCatching {
        val stat = StatFs(context.filesDir.absolutePath)
        stat.availableBlocksLong * stat.blockSizeLong
    }.getOrDefault(0L)

    fun formatBytes(bytes: Long): String = when {
        bytes <= 0L -> "Built-in"
        bytes < 1024L * 1024L -> "${bytes / 1024L} KB"
        bytes < 1024L * 1024L * 1024L -> "${"%.1f".format(bytes / (1024.0 * 1024.0))} MB"
        else -> "${"%.2f".format(bytes / (1024.0 * 1024.0 * 1024.0))} GB"
    }

    /**
     * Builds a safe, shareable/copyable setup snippet for any AI provider.
     * SECURITY GUARANTEE: Stored API keys, tokens, or secrets are NEVER included.
     */
    fun buildSafeConfigSnippet(
        provider: AiProviderType,
        publicModelId: String = "",
        publicEndpoint: String = "",
    ): String = when (provider) {
        AiProviderType.LOCAL_DSP_ONLY -> """
            # GOAT Audio Engine V4.2 — Local DSP
            provider=LOCAL_DSP_ONLY
            requires_api_key=false
            offline=true
            audio_capabilities=EQ,Comp,Limiter,Reverb,Delay,Chorus,4-Stem,Synth,DrumPad
        """.trimIndent()
        AiProviderType.GEMINI_AI_LOGIC -> """
            # Google Gemini via Firebase AI Logic (No API key in APK)
            provider=GEMINI_AI_LOGIC
            docs=https://ai.google.dev/gemini-api/docs
            auth=Firebase App Check (Option A)
            supports_audio_generation=false
            note=Text, lyrics, vocal blueprints & mix analysis only.
        """.trimIndent()
        AiProviderType.OPENAI_COMPATIBLE -> """
            # ChatGPT / OpenAI API (No secret included)
            provider=OPENAI_COMPATIBLE
            docs=https://platform.openai.com/docs
            endpoint=https://api.openai.com/v1/chat/completions
            model=${publicModelId.ifBlank { "gpt-4o-mini" }}
            api_key=<SET_LOCALLY_IN_APP_NEVER_SHARE>
            supports_audio_generation=false
            note=ChatGPT Plus subscription does not include API credits.
        """.trimIndent()
        AiProviderType.SUNO_WORKFLOW -> """
            # Suno Official MCP Bridge (No secret included)
            provider=SUNO_WORKFLOW
            docs=https://api.suno.com/mcp
            auth=Authorized MCP token (configured locally)
            token=<SET_LOCALLY_IN_APP_NEVER_SHARE>
            supports_audio_generation=true
        """.trimIndent()
        AiProviderType.ACE_MUSIC -> """
            # ACE Music Official REST API (No secret included)
            provider=ACE_MUSIC
            docs=https://acemusic.ai/api-docs/
            endpoint=${publicEndpoint.ifBlank { "https://api.acemusic.ai/v1/generate" }}
            api_key=<SET_LOCALLY_IN_APP_NEVER_SHARE>
            supports_audio_generation=true
        """.trimIndent()
        AiProviderType.LOCAL_MODEL_A -> """
            # Local Open-Weight Model Slot (Option C)
            provider=LOCAL_MODEL_A
            auth=Local SHA-256 verified file
            bundle_included=false
            note=Verify license & RAM before installing weights in Model Hub.
        """.trimIndent()
        AiProviderType.EXTERNAL_MODEL_B -> """
            # Custom OpenAI-Compatible Endpoint (No secret included)
            provider=EXTERNAL_MODEL_B
            endpoint=${publicEndpoint.ifBlank { "https://your-provider.example/v1/chat/completions" }}
            model=${publicModelId.ifBlank { "custom-music-v1" }}
            api_key=<SET_LOCALLY_IN_APP_NEVER_SHARE>
        """.trimIndent()
    }

    val supportedRegions: List<RegionComplianceProfile> = listOf(
        RegionComplianceProfile(
            countryCode = "GLOBAL",
            countryName = "Global / Auto",
            localEditingAllowed = true,
            providerNotes = mapOf(
                AiProviderType.LOCAL_DSP_ONLY to "Available everywhere offline.",
                AiProviderType.GEMINI_AI_LOGIC to "Follows Google Cloud / Firebase regional availability.",
                AiProviderType.OPENAI_COMPATIBLE to "Follows OpenAI API supported regions.",
            ),
        ),
        RegionComplianceProfile(
            countryCode = "TR",
            countryName = "Türkiye (TR)",
            localEditingAllowed = true,
            providerNotes = mapOf(
                AiProviderType.LOCAL_DSP_ONLY to "Tüm yerel DAW ve DSP özellikleri açık.",
                AiProviderType.GEMINI_AI_LOGIC to "Firebase AI Logic bölgesel koşullarına göre kullanılabilir.",
                AiProviderType.OPENAI_COMPATIBLE to "OpenAI API hesabınızla kullanılabilir (KVKK / gizlilik onayı ile).",
            ),
        ),
        RegionComplianceProfile(
            countryCode = "DE",
            countryName = "Germany / Deutschland (DE)",
            localEditingAllowed = true,
            providerNotes = mapOf(
                AiProviderType.LOCAL_DSP_ONLY to "Fully enabled offline (never restricted by German locale or language).",
                AiProviderType.GEMINI_AI_LOGIC to "Available subject to EU/GDPR transparency & provider terms.",
                AiProviderType.OPENAI_COMPATIBLE to "Available subject to GDPR DPA & OpenAI API terms.",
                AiProviderType.SUNO_WORKFLOW to "Available only where legally permitted under current provider licensing.",
            ),
        ),
        RegionComplianceProfile(
            countryCode = "EU",
            countryName = "European Union (EU / EEA)",
            localEditingAllowed = true,
            providerNotes = mapOf(
                AiProviderType.LOCAL_DSP_ONLY to "Fully enabled offline under local device processing.",
                AiProviderType.GEMINI_AI_LOGIC to "Check EU AI / GDPR terms on Firebase project.",
            ),
        ),
        RegionComplianceProfile(
            countryCode = "US",
            countryName = "United States (US)",
            localEditingAllowed = true,
            providerNotes = mapOf(
                AiProviderType.LOCAL_DSP_ONLY to "Fully enabled offline.",
                AiProviderType.GEMINI_AI_LOGIC to "Supported.",
                AiProviderType.OPENAI_COMPATIBLE to "Supported.",
            ),
        ),
        RegionComplianceProfile(
            countryCode = "GB",
            countryName = "United Kingdom (UK)",
            localEditingAllowed = true,
            providerNotes = mapOf(
                AiProviderType.LOCAL_DSP_ONLY to "Fully enabled offline.",
            ),
        ),
    )

    fun detectDeviceCountryFallback(): String {
        val code = Locale.getDefault().country.uppercase(Locale.ROOT)
        return when (code) {
            "TR", "DE", "US", "GB" -> code
            else -> "GLOBAL"
        }
    }

    fun isLocalEditingAllowed(countryCode: String): Boolean = true

    fun profileFor(countryCode: String): RegionComplianceProfile =
        supportedRegions.firstOrNull { it.countryCode == countryCode } ?: supportedRegions.first()
}
