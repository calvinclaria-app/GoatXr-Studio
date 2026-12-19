package com.example.domain

enum class FxPresetCategory(val labelTr: String, val labelEn: String) {
    VOCAL("Vokal", "Vocal"),
    BASS("Bas", "Bass"),
    CREATIVE("Yaratıcı", "Creative"),
    MASTER("Mastering", "Mastering"),
    CUSTOM("Özel", "Custom"),
}

data class FxPresetPack(
    val id: String,
    val name: String,
    val category: FxPresetCategory,
    val descriptionTr: String,
    val descriptionEn: String,
    val settings: TrackFxSettings,
    val isBuiltIn: Boolean = true,
)

/**
 * Automatic FX Preset Library with real DSP parameter packs.
 * Auto-recommend suggests a preset on import without overwriting user settings.
 */
object FxPresetLibrary {
    val builtInPresets: List<FxPresetPack> = listOf(
        FxPresetPack(
            id = "fx_pop_vocal_clean",
            name = "Pop Vocal Clean",
            category = FxPresetCategory.VOCAL,
            descriptionTr = "Dengeli parlaklık, net kompresör ve temiz oda hacmi.",
            descriptionEn = "Balanced presence, smooth compression, and clean subtle space.",
            settings = TrackFxSettings(
                eqLowDb = -2.5f, eqMidDb = 1.5f, eqHighDb = 2.5f,
                graphicEqBandsDb = listOf(-4f, -1.5f, 0f, 1.5f, 3f, 2f, 2.5f),
                compThresholdDb = -16f, compRatio = 3.2f, compEnabled = true,
                reverbMix = 0.14f, delayMs = 240f, delayFeedback = 0.2f, delayMix = 0.08f,
                noiseGateDb = -52f, stereoWidth = 1.08f, limiterCeilingDb = -0.5f, limiterEnabled = true,
            ),
        ),
        FxPresetPack(
            id = "fx_female_vocal_air",
            name = "Female Vocal Air",
            category = FxPresetCategory.VOCAL,
            descriptionTr = "İpeksi tiz hava rafı, hafif chorus ve geniş plate reverb.",
            descriptionEn = "Silky high air shelf, gentle chorus widening, and lush reverb.",
            settings = TrackFxSettings(
                eqLowDb = -3.5f, eqMidDb = 1.0f, eqHighDb = 4.0f,
                graphicEqBandsDb = listOf(-5f, -2f, 0f, 1f, 2.5f, 3.5f, 4.5f),
                compThresholdDb = -18f, compRatio = 2.8f, compEnabled = true,
                reverbMix = 0.24f, delayMs = 290f, delayFeedback = 0.26f, delayMix = 0.12f,
                chorusMix = 0.18f, stereoWidth = 1.24f, noiseGateDb = -54f,
            ),
        ),
        FxPresetPack(
            id = "fx_male_vocal_warmth",
            name = "Male Vocal Warmth",
            category = FxPresetCategory.VOCAL,
            descriptionTr = "Göğüs sıcaklığı, analog doygunluk ve kontrollü tiz.",
            descriptionEn = "Warm chest body, soft saturation, and controlled crisp top end.",
            settings = TrackFxSettings(
                eqLowDb = 1.5f, eqMidDb = 1.2f, eqHighDb = 1.0f,
                graphicEqBandsDb = listOf(-2f, 2f, 1.5f, 0.5f, 2f, 1f, 0.5f),
                compThresholdDb = -15f, compRatio = 3.5f, compEnabled = true,
                saturationDrive = 0.22f, reverbMix = 0.16f, delayMs = 210f, delayMix = 0.09f,
                stereoWidth = 1.02f, noiseGateDb = -50f,
            ),
        ),
        FxPresetPack(
            id = "fx_rnb_vocal_space",
            name = "R&B Vocal Space",
            category = FxPresetCategory.VOCAL,
            descriptionTr = "Derin reverb kuyruğu, ping-pong delay ve yumuşak stereo genişlik.",
            descriptionEn = "Lush dreamy reverb, synced delay echo, and silky stereo imaging.",
            settings = TrackFxSettings(
                eqLowDb = -1.5f, eqMidDb = 0.5f, eqHighDb = 2.8f,
                graphicEqBandsDb = listOf(-3f, 0.5f, 0f, 0.5f, 2f, 2.5f, 3f),
                compThresholdDb = -19f, compRatio = 3.0f, compEnabled = true,
                reverbMix = 0.34f, delayMs = 340f, delayFeedback = 0.35f, delayMix = 0.20f,
                chorusMix = 0.22f, stereoWidth = 1.32f, noiseGateDb = -55f,
            ),
        ),
        FxPresetPack(
            id = "fx_edm_vocal_wide",
            name = "EDM Vocal Wide",
            category = FxPresetCategory.VOCAL,
            descriptionTr = "Sidechain synth üzerinde keskin oturan geniş festival vokal zinciri.",
            descriptionEn = "Wide bright festival topline engineered to cut over heavy synths.",
            settings = TrackFxSettings(
                eqLowDb = -4.0f, eqMidDb = 2.0f, eqHighDb = 4.2f,
                graphicEqBandsDb = listOf(-6f, -2.5f, -0.5f, 1.5f, 3.5f, 4f, 4.5f),
                compThresholdDb = -20f, compRatio = 4.5f, compEnabled = true,
                reverbMix = 0.28f, delayMs = 238f, delayFeedback = 0.32f, delayMix = 0.18f,
                chorusMix = 0.30f, saturationDrive = 0.16f, stereoWidth = 1.48f,
            ),
        ),
        FxPresetPack(
            id = "fx_club_bass_punch",
            name = "Club Bass Punch",
            category = FxPresetCategory.BASS,
            descriptionTr = "Güçlü kick/bas darbesi, harmonik zenginlik ve sıkı kompresyon.",
            descriptionEn = "Tight punchy low-end impact with harmonic drive and glue compression.",
            settings = TrackFxSettings(
                eqLowDb = 4.2f, eqMidDb = -1.5f, eqHighDb = 0.5f,
                graphicEqBandsDb = listOf(4.5f, 3.5f, 0.5f, -1.5f, -0.5f, 0.5f, 0f),
                bassEnhance = 0.62f, subBassMix = 0.34f, saturationDrive = 0.28f,
                compThresholdDb = -14f, compRatio = 4.0f, compEnabled = true,
                stereoWidth = 0.85f, limiterCeilingDb = -0.5f, limiterEnabled = true,
            ),
        ),
        FxPresetPack(
            id = "fx_deep_sub_bass",
            name = "Deep Sub Bass",
            category = FxPresetCategory.BASS,
            descriptionTr = "Derin sub-oktav harmonik sentezi ve odaklanmış mono alt frekans.",
            descriptionEn = "Rich sub-octave reinforcement with focused mono-tight foundation.",
            settings = TrackFxSettings(
                eqLowDb = 5.0f, eqMidDb = -2.0f, eqHighDb = -1.5f,
                graphicEqBandsDb = listOf(6f, 4f, 0f, -2f, -1.5f, -1f, -2f),
                bassEnhance = 0.72f, subBassMix = 0.65f, saturationDrive = 0.18f,
                compThresholdDb = -12f, compRatio = 3.5f, compEnabled = true,
                stereoWidth = 0.65f, limiterCeilingDb = -0.4f, limiterEnabled = true,
            ),
        ),
        FxPresetPack(
            id = "fx_hyperpop_sat",
            name = "Hyperpop Saturation",
            category = FxPresetCategory.CREATIVE,
            descriptionTr = "Yüksek analog doygunluk, parlak üst harmonikler ve ultra geniş alan.",
            descriptionEn = "Aggressive harmonic saturation, bright sheen, and ultra-wide stereo.",
            settings = TrackFxSettings(
                eqLowDb = 1.0f, eqMidDb = 2.0f, eqHighDb = 4.5f,
                graphicEqBandsDb = listOf(1.5f, 0f, -1f, 2f, 4f, 4.5f, 5f),
                saturationDrive = 0.72f, chorusMix = 0.38f, delayMs = 175f, delayMix = 0.16f,
                compThresholdDb = -22f, compRatio = 5.5f, compEnabled = true,
                stereoWidth = 1.62f, limiterCeilingDb = -0.2f, limiterEnabled = true,
            ),
        ),
        FxPresetPack(
            id = "fx_retro_tape",
            name = "Retro Tape",
            category = FxPresetCategory.CREATIVE,
            descriptionTr = "Nostaljik sıcak bant doygunluğu, yumuşak tizler ve slapback echo.",
            descriptionEn = "Nostalgic warm tape color, rounded highs, and vintage slapback echo.",
            settings = TrackFxSettings(
                eqLowDb = 2.2f, eqMidDb = 1.0f, eqHighDb = -2.2f,
                graphicEqBandsDb = listOf(1.5f, 2.5f, 1.5f, 0.5f, -0.5f, -2f, -3.5f),
                saturationDrive = 0.38f, chorusMix = 0.16f, reverbMix = 0.22f,
                delayMs = 135f, delayFeedback = 0.22f, delayMix = 0.14f,
                compThresholdDb = -16f, compRatio = 2.6f, compEnabled = true,
                stereoWidth = 1.12f,
            ),
        ),
        FxPresetPack(
            id = "fx_cinematic_reverb",
            name = "Cinematic Reverb",
            category = FxPresetCategory.CREATIVE,
            descriptionTr = "Büyük konser salonu ambiyansı ve uzun atmosferik kuyruk.",
            descriptionEn = "Wide cinematic concert-hall ambience with atmospheric sustain.",
            settings = TrackFxSettings(
                eqLowDb = -1.0f, eqMidDb = 0.5f, eqHighDb = 2.0f,
                graphicEqBandsDb = listOf(-2f, 0f, 1f, 0.5f, 1.5f, 2.5f, 3f),
                reverbMix = 0.56f, delayMs = 410f, delayFeedback = 0.42f, delayMix = 0.24f,
                chorusMix = 0.20f, stereoWidth = 1.55f, compThresholdDb = -16f, compEnabled = true,
            ),
        ),
        FxPresetPack(
            id = "fx_mastering_starter",
            name = "Mastering Starter",
            category = FxPresetCategory.MASTER,
            descriptionTr = "Yumuşak master EQ, hafif tutkal kompresör, genişlik ve -0.3 dB limiter.",
            descriptionEn = "Subtle mastering polish with glue compression, air, and true limiter.",
            settings = TrackFxSettings(
                eqLowDb = 0.8f, eqMidDb = -0.4f, eqHighDb = 1.2f,
                graphicEqBandsDb = listOf(1.2f, 0.5f, -0.5f, 0f, 0.8f, 1.2f, 1.5f),
                bassEnhance = 0.18f, compThresholdDb = -12f, compRatio = 1.8f, compEnabled = true,
                stereoWidth = 1.14f, limiterCeilingDb = -0.3f, limiterEnabled = true,
            ),
        ),
    )

    fun defaultResetSettings(): TrackFxSettings = TrackFxSettings()

    fun findById(id: String): FxPresetPack? = builtInPresets.firstOrNull { it.id == id }

    /**
     * Non-destructive smart recommendation based on track type and filename hints.
     */
    fun recommendPresetFor(trackType: TrackType, fileName: String = ""): FxPresetPack {
        val lower = fileName.lowercase()
        return when {
            lower.contains("female") || lower.contains("kadin") || lower.contains("soprano") ->
                builtInPresets.first { it.id == "fx_female_vocal_air" }
            lower.contains("male") || lower.contains("erkek") || lower.contains("baritone") ->
                builtInPresets.first { it.id == "fx_male_vocal_warmth" }
            lower.contains("sub") || lower.contains("808") ->
                builtInPresets.first { it.id == "fx_deep_sub_bass" }
            lower.contains("edm") || lower.contains("club") ->
                if (trackType == TrackType.BASS || trackType == TrackType.DRUMS)
                    builtInPresets.first { it.id == "fx_club_bass_punch" }
                else builtInPresets.first { it.id == "fx_edm_vocal_wide" }
            trackType == TrackType.BASS -> builtInPresets.first { it.id == "fx_club_bass_punch" }
            trackType == TrackType.DRUMS -> builtInPresets.first { it.id == "fx_club_bass_punch" }
            trackType == TrackType.SYNTH -> builtInPresets.first { it.id == "fx_cinematic_reverb" }
            trackType == TrackType.HARMONY || trackType == TrackType.ADLIB ->
                builtInPresets.first { it.id == "fx_rnb_vocal_space" }
            trackType == TrackType.BEAT -> builtInPresets.first { it.id == "fx_mastering_starter" }
            else -> builtInPresets.first { it.id == "fx_pop_vocal_clean" }
        }
    }
}
