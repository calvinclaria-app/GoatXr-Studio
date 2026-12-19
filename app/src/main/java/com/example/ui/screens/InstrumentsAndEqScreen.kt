package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.DspEffects
import com.example.audio.SynthInstrument
import com.example.audio.SynthParams
import com.example.audio.SynthWaveform
import com.example.core.GoatStrings
import com.example.data.local.TrackEntity
import com.example.domain.TrackFxSettings
import com.example.ui.components.SectionHeader
import com.example.ui.components.StudioRackCard
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioBevel
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioRack
import com.example.ui.theme.StudioViolet

@Composable
fun InstrumentsAndEqScreen(
    strings: GoatStrings,
    tracks: List<TrackEntity>,
    onPreviewSynth: (SynthParams, Boolean) -> Unit,
    onRenderSynthToTrack: (SynthParams, Boolean, String) -> Unit,
    onApplyFxToTrack: (Long, TrackFxSettings) -> Unit,
) {
    var activeTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(strings.instSynthTab, strings.instBassTab, strings.instEqTab, strings.instFxTab)

    var selectedTrackId by remember(tracks) { mutableStateOf(tracks.firstOrNull()?.id) }
    val selectedTrack = tracks.firstOrNull { it.id == selectedTrackId } ?: tracks.firstOrNull()

    // Synth state
    var synthParams by remember { mutableStateOf(SynthInstrument.presets.values.first()) }
    var synthLabel by remember { mutableStateOf(SynthInstrument.presets.keys.first()) }
    var playChord by remember { mutableStateOf(false) }

    // Track FX / EQ / Bass state synced from selectedTrack
    val eqBands = remember(selectedTrack?.id, selectedTrack?.graphicEqCsv) {
        val parsed = selectedTrack?.let { DspEffects.parseGraphicEqCsv(it.graphicEqCsv) } ?: List(7) { 0f }
        mutableStateListOf<Float>().apply { addAll(parsed) }
    }
    var bassEnhance by remember(selectedTrack?.id) { mutableFloatStateOf(selectedTrack?.bassEnhance ?: 0f) }
    var subBassMix by remember(selectedTrack?.id) { mutableFloatStateOf(selectedTrack?.subBassMix ?: 0f) }
    var saturationDrive by remember(selectedTrack?.id) { mutableFloatStateOf(selectedTrack?.saturationDrive ?: 0f) }
    var compEnabled by remember(selectedTrack?.id) { mutableStateOf(selectedTrack?.compEnabled ?: false) }
    var compThreshold by remember(selectedTrack?.id) { mutableFloatStateOf(selectedTrack?.compThresholdDb ?: -14f) }
    var noiseGateDb by remember(selectedTrack?.id) { mutableFloatStateOf(selectedTrack?.noiseGateDb ?: -72f) }
    var chorusMix by remember(selectedTrack?.id) { mutableFloatStateOf(selectedTrack?.chorusMix ?: 0f) }
    var delayMix by remember(selectedTrack?.id) { mutableFloatStateOf(selectedTrack?.delayMix ?: 0f) }
    var delayMs by remember(selectedTrack?.id) { mutableFloatStateOf(selectedTrack?.delayMs ?: 260f) }
    var reverbMix by remember(selectedTrack?.id) { mutableFloatStateOf(selectedTrack?.reverbMix ?: 0f) }
    var stereoWidth by remember(selectedTrack?.id) { mutableFloatStateOf(selectedTrack?.stereoWidth ?: 1f) }

    fun pushFxToTrack() {
        val tid = selectedTrack?.id ?: return
        onApplyFxToTrack(
            tid,
            TrackFxSettings(
                eqLowDb = selectedTrack.eqLowDb,
                eqMidDb = selectedTrack.eqMidDb,
                eqHighDb = selectedTrack.eqHighDb,
                graphicEqBandsDb = eqBands.toList(),
                bassEnhance = bassEnhance,
                subBassMix = subBassMix,
                compThresholdDb = compThreshold,
                compRatio = selectedTrack.compRatio,
                compEnabled = compEnabled,
                reverbMix = reverbMix,
                delayMs = delayMs,
                delayFeedback = selectedTrack.delayFeedback,
                delayMix = delayMix,
                chorusMix = chorusMix,
                saturationDrive = saturationDrive,
                stereoWidth = stereoWidth,
                noiseGateDb = noiseGateDb,
            ),
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(
            selectedTabIndex = activeTab,
            containerColor = StudioRack,
            contentColor = StudioAmber,
        ) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = activeTab == idx,
                    onClick = { activeTab = idx },
                    text = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag("inst_tab_$idx"),
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                SectionHeader(
                    title = strings.instTitle,
                    subtitle = strings.instSubtitle,
                    icon = if (activeTab == 2) Icons.Rounded.Equalizer else Icons.Rounded.Tune,
                    accent = StudioAmber,
                )
            }

            if (activeTab > 0 && tracks.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(strings.instSelectTrack, style = MaterialTheme.typography.labelSmall, color = StudioCyan)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            tracks.forEach { t ->
                                FilterChip(
                                    selected = t.id == selectedTrack?.id,
                                    onClick = { selectedTrackId = t.id },
                                    label = { Text(t.name) },
                                )
                            }
                        }
                    }
                }
            }

            when (activeTab) {
                // TAB 0: Synth Instrument
                0 -> {
                    item {
                        StudioRackCard(borderColor = StudioViolet.copy(alpha = 0.45f)) {
                            Text(strings.instPreset, style = MaterialTheme.typography.titleSmall, color = StudioViolet)
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                SynthInstrument.presets.forEach { (name, preset) ->
                                    FilterChip(
                                        selected = synthLabel == name,
                                        onClick = {
                                            synthLabel = name
                                            synthParams = preset
                                        },
                                        label = { Text(name) },
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Text("Waveform", style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                SynthWaveform.entries.forEach { wf ->
                                    FilterChip(
                                        selected = synthParams.waveform == wf,
                                        onClick = { synthParams = synthParams.copy(waveform = wf) },
                                        label = { Text(wf.label) },
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            // Note Pad Row
                            Text("Note / Pitch", style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(4.dp))
                            val notes = listOf("A1" to -36, "C2" to -33, "E2" to -29, "A2" to -24, "C3" to -21, "E3" to -17, "A3" to -12, "C4" to -9, "A4" to 0)
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                notes.forEach { (n, semi) ->
                                    val freq = SynthInstrument.noteFreqHz(semi)
                                    val isSel = kotlin.math.abs(synthParams.baseFreqHz - freq) < 2f
                                    FilterChip(
                                        selected = isSel,
                                        onClick = { synthParams = synthParams.copy(baseFreqHz = freq) },
                                        label = { Text(n, fontFamily = MonoFontFamily) },
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("Minor Triad Chord", style = MaterialTheme.typography.bodySmall)
                                Switch(checked = playChord, onCheckedChange = { playChord = it })
                            }
                            InstSlider("Filter Cutoff", synthParams.filterCutoffHz, 160f..8000f, "${synthParams.filterCutoffHz.toInt()} Hz", StudioCyan) {
                                synthParams = synthParams.copy(filterCutoffHz = it)
                            }
                            InstSlider("Attack", synthParams.attackSec, 0.004f..0.6f, "${(synthParams.attackSec * 1000).toInt()} ms", StudioAmber) {
                                synthParams = synthParams.copy(attackSec = it)
                            }
                            InstSlider("Release", synthParams.releaseSec, 0.05f..1.2f, "${(synthParams.releaseSec * 1000).toInt()} ms", StudioAmber) {
                                synthParams = synthParams.copy(releaseSec = it)
                            }
                            InstSlider("Sub-Octave Layer", synthParams.subBassBoost, 0f..1f, "${(synthParams.subBassBoost * 100).toInt()}%", StudioEmerald) {
                                synthParams = synthParams.copy(subBassBoost = it)
                            }
                            InstSlider("LFO Rate", synthParams.lfoRateHz, 0f..10f, "${"%.1f".format(synthParams.lfoRateHz)} Hz", StudioViolet) {
                                synthParams = synthParams.copy(lfoRateHz = it)
                            }
                            InstSlider("Duration", synthParams.durationSec, 0.6f..6.0f, "${"%.1f".format(synthParams.durationSec)} s", StudioCyan) {
                                synthParams = synthParams.copy(durationSec = it)
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(
                                    onClick = { onPreviewSynth(synthParams, playChord) },
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("synth_preview_button"),
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(strings.instPreviewTone)
                                }
                                Button(
                                    onClick = { onRenderSynthToTrack(synthParams, playChord, "$synthLabel (${synthParams.baseFreqHz.toInt()}Hz)") },
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("synth_render_button"),
                                    colors = ButtonDefaults.buttonColors(containerColor = StudioAmber, contentColor = StudioObsidian),
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(strings.instRenderToTrack, fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }
                        }
                    }
                }

                // TAB 1: Bass Enhancer
                1 -> {
                    item {
                        StudioRackCard(borderColor = StudioAmber.copy(alpha = 0.4f)) {
                            Text("Bass Enhancer & Sub-Harmonic Drive", style = MaterialTheme.typography.titleMedium, color = StudioAmber)
                            Spacer(Modifier.height(8.dp))
                            InstSlider("Low-End Enhancer (<130 Hz)", bassEnhance, 0f..1f, "${(bassEnhance * 100).toInt()}%", StudioAmber) { bassEnhance = it }
                            InstSlider("Sub-Bass Generator (<95 Hz)", subBassMix, 0f..1f, "${(subBassMix * 100).toInt()}%", StudioEmerald) { subBassMix = it }
                            InstSlider("Analog Saturation Drive", saturationDrive, 0f..1f, "${(saturationDrive * 100).toInt()}%", StudioCyan) { saturationDrive = it }
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = { pushFxToTrack() },
                                enabled = selectedTrack != null,
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("bass_apply_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = StudioAmber, contentColor = StudioObsidian),
                            ) {
                                Text(strings.instApplyToTrack, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // TAB 2: 7-Band Graphic EQ
                2 -> {
                    item {
                        StudioRackCard(borderColor = StudioEmerald.copy(alpha = 0.4f)) {
                            Text("7-Band Graphic Equalizer", style = MaterialTheme.typography.titleMedium, color = StudioEmerald)
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                DspEffects.GRAPHIC_EQ_PRESETS.forEach { (presetName, gains) ->
                                    FilterChip(
                                        selected = false,
                                        onClick = {
                                            gains.forEachIndexed { i, v -> eqBands[i] = v }
                                        },
                                        label = { Text(presetName) },
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            // Real-time EQ Curve Bar Visualization
                            Surface(
                                modifier = Modifier.fillMaxWidth().height(110.dp),
                                shape = RoundedCornerShape(12.dp),
                                color = StudioRack,
                                border = BorderStroke(1.dp, StudioBevel),
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 14.dp)) {
                                    val midY = size.height / 2f
                                    drawLine(StudioBevel, Offset(0f, midY), Offset(size.width, midY), strokeWidth = 2f)
                                    val slot = size.width / 7f
                                    val barW = slot * 0.48f
                                    for (i in 0 until 7) {
                                        val db = eqBands.getOrElse(i) { 0f }.coerceIn(-12f, 12f)
                                        val cx = i * slot + slot / 2f
                                        val h = (kotlin.math.abs(db) / 12f) * (size.height * 0.44f)
                                        val topY = if (db >= 0f) midY - h else midY
                                        val col = when {
                                            db > 2f -> StudioAmber
                                            db < -2f -> StudioCyan
                                            else -> StudioEmerald
                                        }
                                        drawRoundRect(
                                            color = col,
                                            topLeft = Offset(cx - barW / 2f, topY),
                                            size = Size(barW, h.coerceAtLeast(4f)),
                                            cornerRadius = CornerRadius(6f, 6f),
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            DspEffects.GRAPHIC_EQ_LABELS.forEachIndexed { idx, freq ->
                                InstSlider(
                                    label = "$freq Hz",
                                    value = eqBands[idx],
                                    range = -12f..12f,
                                    readout = "${if (eqBands[idx] > 0f) "+" else ""}${"%.1f".format(eqBands[idx])} dB",
                                    accent = StudioEmerald,
                                ) { eqBands[idx] = it }
                            }
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = { pushFxToTrack() },
                                enabled = selectedTrack != null,
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("eq_apply_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = StudioEmerald, contentColor = StudioObsidian),
                            ) {
                                Text(strings.instApplyToTrack, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // TAB 3: Full V3 Effects Rack
                3 -> {
                    item {
                        StudioRackCard(borderColor = StudioCyan.copy(alpha = 0.4f)) {
                            Text("Extended Audio Engine V3 FX Rack", style = MaterialTheme.typography.titleMedium, color = StudioCyan)
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("Dynamics Compressor", style = MaterialTheme.typography.titleSmall)
                                Switch(checked = compEnabled, onCheckedChange = { compEnabled = it })
                            }
                            if (compEnabled) {
                                InstSlider("Threshold", compThreshold, -36f..0f, "${"%.1f".format(compThreshold)} dB", StudioAmber) { compThreshold = it }
                            }
                            InstSlider("Noise Gate / Reduction", noiseGateDb, -72f..-18f, if (noiseGateDb <= -68f) "Off" else "${noiseGateDb.toInt()} dB", StudioCyan) { noiseGateDb = it }
                            InstSlider("Stereo Chorus", chorusMix, 0f..0.8f, "${(chorusMix * 100).toInt()}%", StudioViolet) { chorusMix = it }
                            InstSlider("Ping-Pong Delay", delayMix, 0f..0.8f, "${(delayMix * 100).toInt()}%", StudioCyan) { delayMix = it }
                            if (delayMix > 0.02f) {
                                InstSlider("Delay Time", delayMs, 60f..800f, "${delayMs.toInt()} ms", StudioAmber) { delayMs = it }
                            }
                            InstSlider("Schroeder Reverb", reverbMix, 0f..0.85f, "${(reverbMix * 100).toInt()}%", StudioEmerald) { reverbMix = it }
                            InstSlider("Mid/Side Stereo Width", stereoWidth, 0f..2f, "${(stereoWidth * 100).toInt()}%", StudioAmber) { stereoWidth = it }
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = { pushFxToTrack() },
                                enabled = selectedTrack != null,
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("fx_rack_apply_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = StudioCyan, contentColor = StudioObsidian),
                            ) {
                                Text(strings.instApplyToTrack, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun InstSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    readout: String,
    accent: Color,
    onChange: (Float) -> Unit,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall)
            Text(readout, style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = accent)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
        )
    }
}
