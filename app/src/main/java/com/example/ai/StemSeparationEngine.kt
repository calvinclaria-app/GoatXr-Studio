package com.example.ai

import com.example.domain.AiProviderType

data class StemModelProfile(
    val id: String,
    val name: String,
    val architecture: String,
    val supportedStemIds: Set<String>,
    val isAvailableLocally: Boolean,
    val minRamMb: Long,
    val license: String,
    val notesTr: String,
    val notesEn: String,
)

data class StemCategorySpec(
    val id: String,
    val labelTr: String,
    val labelEn: String,
    val group: String,
)

/**
 * Capability-aware Professional Stem Separation Engine Catalogue (up to 40 outputs).
 * HONESTY RULE: Never fabricate 40 outputs from a 4-stem DSP separator.
 * Local DSP produces 4 real stems (`vocals`, `instrumental`, `bass`, `drums`);
 * advanced stem targets remain clearly marked as requiring compatible external/neural models.
 */
object StemSeparationCatalogue {

    val all40Stems: List<StemCategorySpec> = listOf(
        // Vocals (1-7)
        StemCategorySpec("vocals", "Vokal (Ana)", "Vocals (Full)", "Vocals"),
        StemCategorySpec("lead_vocal", "Lead Vokal", "Lead Vocal", "Vocals"),
        StemCategorySpec("backing_vocals", "Geri Vokaller", "Backing Vocals", "Vocals"),
        StemCategorySpec("harmony_vocals", "Armoni Vokalleri", "Harmony Vocals", "Vocals"),
        StemCategorySpec("adlibs", "Ad-Lib Katmanı", "Ad-Libs", "Vocals"),
        StemCategorySpec("choir", "Koro", "Choir", "Vocals"),
        StemCategorySpec("spoken_word", "Konuşma / Rap", "Spoken / Rap", "Vocals"),
        // Core Mix (8)
        StemCategorySpec("instrumental", "Enstrümantal", "Instrumental", "Mix"),
        // Drums & Percussion (9-18)
        StemCategorySpec("drums", "Davul (Tam)", "Drums (Full)", "Drums"),
        StemCategorySpec("kick", "Kick", "Kick", "Drums"),
        StemCategorySpec("snare", "Snare", "Snare", "Drums"),
        StemCategorySpec("clap", "Clap", "Clap", "Drums"),
        StemCategorySpec("hihat_closed", "Hi-Hat Kapalı", "Hi-Hat Closed", "Drums"),
        StemCategorySpec("hihat_open", "Hi-Hat Açık", "Hi-Hat Open", "Drums"),
        StemCategorySpec("toms", "Tomlar", "Toms", "Drums"),
        StemCategorySpec("cymbals", "Ziller / Crash", "Cymbals / Crash", "Drums"),
        StemCategorySpec("percussion", "Perküsyon", "Percussion", "Drums"),
        StemCategorySpec("shakers", "Shaker / Tambourine", "Shakers", "Drums"),
        // Bass (19-21)
        StemCategorySpec("bass", "Bas (Tam)", "Bass (Full)", "Bass"),
        StemCategorySpec("sub_bass", "Sub Bas / 808", "Sub Bass / 808", "Bass"),
        StemCategorySpec("electric_bass", "Elektrik Bas", "Electric Bass", "Bass"),
        // Guitars (22-25)
        StemCategorySpec("guitar", "Gitar (Tam)", "Guitar (Full)", "Guitars"),
        StemCategorySpec("acoustic_guitar", "Akustik Gitar", "Acoustic Guitar", "Guitars"),
        StemCategorySpec("electric_guitar", "Elektro Gitar", "Electric Guitar", "Guitars"),
        StemCategorySpec("rhythm_guitar", "Ritim Gitar", "Rhythm Guitar", "Guitars"),
        // Keys & Synths (26-31)
        StemCategorySpec("piano", "Piyano", "Piano", "Keys & Synth"),
        StemCategorySpec("electric_piano", "Elektrik Piyano", "Electric Piano / Rhodes", "Keys & Synth"),
        StemCategorySpec("synth_lead", "Synth Lead", "Synth Lead", "Keys & Synth"),
        StemCategorySpec("synth_pad", "Synth Pad", "Synth Pad", "Keys & Synth"),
        StemCategorySpec("arp", "Arpeggiator", "Arpeggiator", "Keys & Synth"),
        StemCategorySpec("organ", "Org", "Organ", "Keys & Synth"),
        // Orchestral & Winds (32-36)
        StemCategorySpec("strings", "Yaylılar", "Strings", "Orchestral"),
        StemCategorySpec("brass", "Bakır Nefesliler", "Brass", "Orchestral"),
        StemCategorySpec("sax", "Saksafon", "Saxophone", "Orchestral"),
        StemCategorySpec("flute", "Flüt / Nefesli", "Flute / Woodwinds", "Orchestral"),
        StemCategorySpec("plucks", "Pluck / Arp", "Plucks", "Orchestral"),
        // FX & Ambience (37-40)
        StemCategorySpec("fx_risers", "FX / Riser", "FX / Risers", "FX"),
        StemCategorySpec("impacts", "Impact / Drop", "Impacts", "FX"),
        StemCategorySpec("reverb_tail", "Reverb Kuyruğu", "Reverb Tail", "FX"),
        StemCategorySpec("other", "Diğer / Karışık", "Other / Residual", "FX"),
    )

    val localFourStems = setOf("vocals", "instrumental", "bass", "drums")

    val models: List<StemModelProfile> = listOf(
        StemModelProfile(
            id = "local_dsp_4stem",
            name = "GOAT Local DSP (4-Stem)",
            architecture = "On-Device Mid/Side + Multiband",
            supportedStemIds = localFourStems,
            isAvailableLocally = true,
            minRamMb = 512L,
            license = "Apache-2.0 (Built-in)",
            notesTr = "Cihaz üzerinde ücretsiz çalışır. Gerçek 4 stem üretir (Vokal, Enstrümantal, Bas, Davul).",
            notesEn = "Free offline on-device separator producing 4 real stems (Vocals, Instrumental, Bass, Drums).",
        ),
        StemModelProfile(
            id = "demucs_ht_6stem",
            name = "Demucs HT-6 (Adapter)",
            architecture = "Hybrid Transformer Demucs (external weights)",
            supportedStemIds = setOf("vocals", "drums", "bass", "guitar", "piano", "other"),
            isAvailableLocally = false,
            minRamMb = 4096L,
            license = "MIT (Meta Research)",
            notesTr = "Harici ağırlık dosyası gerektirir (APK içinde gömülü değildir). 6 stem destekler.",
            notesEn = "Requires external Demucs weights (not bundled in APK). Supports 6 stems.",
        ),
        StemModelProfile(
            id = "mdx_net_hq",
            name = "MDX-Net HQ (Adapter)",
            architecture = "Frequency-domain MDX-Net (external weights)",
            supportedStemIds = setOf("vocals", "instrumental", "lead_vocal", "backing_vocals"),
            isAvailableLocally = false,
            minRamMb = 3072L,
            license = "MIT (Open-Source Community)",
            notesTr = "Vokal/enstrümantal kalitesi için harici ONNX ağırlıkları veya API gerekir.",
            notesEn = "Requires external ONNX weights or API adapter for vocal/instrumental isolation.",
        ),
        StemModelProfile(
            id = "bs_roformer_pro",
            name = "BS-Roformer (Adapter)",
            architecture = "Band-Split Rotary Transformer (GPU/API)",
            supportedStemIds = setOf("vocals", "lead_vocal", "backing_vocals", "instrumental", "drums", "bass", "piano", "guitar", "other"),
            isAvailableLocally = false,
            minRamMb = 6144L,
            license = "MIT",
            notesTr = "Yüksek VRAM / harici sunucu API'si gerektirir; yerel cihazda yalnızca adapter görünümü.",
            notesEn = "Requires high-VRAM GPU or external API adapter; listed as target architecture.",
        ),
        StemModelProfile(
            id = "ext_40stem_api",
            name = "External 40-Stem Studio API",
            architecture = "Authorized Cloud Multi-Stem REST Endpoint",
            supportedStemIds = all40Stems.map { it.id }.toSet(),
            isAvailableLocally = false,
            minRamMb = 1024L,
            license = "Provider Terms (user-paid API)",
            notesTr = "40 profesyonel kategorinin tamamını yalnızca harici ücretli çoklu-stem API bağlandığında ve açık onay verildiğinde çalıştırır.",
            notesEn = "All 40 stem categories require an authorized external multi-stem API and explicit upload/cost consent.",
        ),
    )

    fun supportedCount(modelId: String): Int =
        models.firstOrNull { it.id == modelId }?.supportedStemIds?.size ?: 0
}
