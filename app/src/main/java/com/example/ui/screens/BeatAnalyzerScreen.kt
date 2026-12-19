package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.AiMixInsight
import com.example.domain.AiTaskState
import com.example.domain.AudioAnalysisReport
import com.example.domain.RightsDeclaration
import com.example.domain.StudioDestination
import com.example.ui.components.MetricPill
import com.example.ui.components.RightsDisclosureCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StudioRackCard
import com.example.ui.components.WaveformCanvas
import com.example.ui.components.formatTimeMs
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCoral
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioRack

@Composable
fun BeatAnalyzerScreen(
    beatReport: AudioAnalysisReport?,
    aiInsightState: AiTaskState<AiMixInsight>,
    activeProviderLabel: String,
    onImportBeat: (android.net.Uri, RightsDeclaration) -> Unit,
    onLoadReferenceSession: () -> Unit,
    onRequestAiInsight: () -> Unit,
    onNavigate: (StudioDestination) -> Unit,
) {
    val beatPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportBeat(uri, RightsDeclaration.OWN_ORIGINAL)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            SectionHeader(
                title = "Beat Analyzer",
                subtitle = "On-device DSP detection • BPM, key, transients & structure",
                icon = Icons.Rounded.GraphicEq,
                accent = StudioAmber,
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = { beatPicker.launch(arrayOf("audio/*", "application/ogg")) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("analyzer_import_beat_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StudioAmber,
                        contentColor = StudioObsidian,
                    ),
                ) {
                    Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Import Beat", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onLoadReferenceSession,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("analyzer_load_ref_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = StudioCyan),
                ) {
                    Text("Ref Beat Kit", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        if (beatReport == null) {
            item {
                StudioRackCard {
                    Text("No instrumental analyzed yet", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Import any MP3, WAV, FLAC, AAC, M4A, or OGG file to extract real BPM, Krumhansl musical key, beat grid, song sections, and onset transients.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            item { RightsDisclosureCard() }
        } else {
            // Visual Waveform + Beat Grid + Onset Markers
            item {
                StudioRackCard(borderColor = StudioAmber.copy(alpha = 0.35f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("WAVEFORM • BEAT GRID • ONSETS", style = MaterialTheme.typography.labelSmall, color = StudioAmber)
                        Text(
                            formatTimeMs(beatReport.durationMs),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    WaveformCanvas(
                        peaks = beatReport.waveformPeaks,
                        waveColor = StudioAmber,
                        beatGridMs = beatReport.beatGridMs,
                        onsetTimesMs = beatReport.onsetTimesMs,
                        sections = beatReport.sections,
                        durationMs = beatReport.durationMs,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(126.dp),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Engine: ${beatReport.engineVersion} • Amber lines = bar downbeats • Cyan dots = detected transients",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Key Telemetry Tiles
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricPill(
                            "TEMPO (${(beatReport.bpmConfidence * 100).toInt()}% conf)",
                            "${"%.1f".format(beatReport.bpm)} BPM",
                            StudioAmber,
                            Modifier.weight(1f),
                        )
                        MetricPill(
                            "KEY & SCALE (${(beatReport.keyConfidence * 100).toInt()}%)",
                            "${beatReport.musicalKey} ${beatReport.scale}",
                            StudioCyan,
                            Modifier.weight(1f),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricPill("TIME SIG", beatReport.timeSignature, StudioEmerald, Modifier.weight(1f))
                        MetricPill("PEAK / RMS", "${"%.1f".format(beatReport.peakDb)} / ${"%.1f".format(beatReport.rmsDb)} dB", StudioAmber, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricPill("DYNAMIC RANGE", "${"%.1f".format(beatReport.dynamicRangeDb)} dB", StudioCyan, Modifier.weight(1f))
                        MetricPill("ONSETS FOUND", "${beatReport.onsetTimesMs.size}", StudioEmerald, Modifier.weight(1f))
                    }
                }
            }

            // Detected Song Structure
            item {
                StudioRackCard {
                    Text("Detected Song Structure", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        beatReport.sections.forEach { sec ->
                            val isChorus = sec.label == "Chorus"
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                color = if (isChorus) StudioAmber.copy(alpha = 0.14f) else StudioRack,
                                border = BorderStroke(1.dp, if (isChorus) StudioAmber.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column {
                                        Text(
                                            sec.label,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (isChorus) StudioAmber else MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            "${formatTimeMs(sec.startMs)} → ${formatTimeMs(sec.endMs)}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            "${"%.1f".format(sec.energyDb)} dBFS",
                                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                            color = StudioCyan,
                                        )
                                        Text(
                                            "${"%.1f".format(sec.onsetDensity)} hits/s",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // AI Mix & Sync Intelligence Card
            item {
                StudioRackCard(borderColor = StudioCyan.copy(alpha = 0.35f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("AI Mix & Sync Intelligence", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Provider: $activeProviderLabel",
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioCyan,
                            )
                        }
                        Button(
                            onClick = onRequestAiInsight,
                            enabled = aiInsightState !is AiTaskState.Loading,
                            modifier = Modifier.testTag("analyzer_ai_insight_button"),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = StudioCyan,
                                contentColor = StudioObsidian,
                            ),
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Analyze", fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    when (aiInsightState) {
                        is AiTaskState.Idle -> Text(
                            "Tap Analyze to interpret your real BPM, key, dynamics, and song sections into tailored EQ, compression, and vocal pocket notes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        is AiTaskState.Loading -> Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = StudioCyan, strokeWidth = 2.dp)
                            Spacer(Modifier.width(10.dp))
                            Text(aiInsightState.status, style = MaterialTheme.typography.bodySmall, color = StudioCyan)
                        }
                        is AiTaskState.Streaming -> Text(aiInsightState.partialText, style = MaterialTheme.typography.bodySmall, color = StudioCyan)
                        is AiTaskState.Error -> Text(aiInsightState.message, style = MaterialTheme.typography.bodySmall, color = StudioCoral)
                        is AiTaskState.Success -> {
                            val data = aiInsightState.data
                            Text(data.summary, style = MaterialTheme.typography.bodyMedium)
                            if (data.syncDiagnostics.isNotEmpty()) {
                                Spacer(Modifier.height(10.dp))
                                Text("SYNC DIAGNOSTICS", style = MaterialTheme.typography.labelSmall, color = StudioAmber)
                                data.syncDiagnostics.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                            }
                            if (data.eqAndFxSuggestions.isNotEmpty()) {
                                Spacer(Modifier.height(10.dp))
                                Text("EQ & FX CHAIN", style = MaterialTheme.typography.labelSmall, color = StudioEmerald)
                                data.eqAndFxSuggestions.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                            }
                            if (data.arrangementNotes.isNotEmpty()) {
                                Spacer(Modifier.height(10.dp))
                                Text("ARRANGEMENT", style = MaterialTheme.typography.labelSmall, color = StudioCyan)
                                data.arrangementNotes.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text("via ${data.providerUsed}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = { onNavigate(StudioDestination.VOCAL_STUDIO) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StudioEmerald,
                        contentColor = StudioObsidian,
                    ),
                ) {
                    Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Next: Add & Auto-Align Vocals", fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
