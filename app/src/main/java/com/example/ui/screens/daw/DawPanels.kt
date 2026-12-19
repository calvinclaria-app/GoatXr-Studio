package com.example.ui.screens.daw

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.DrumAndKeyboardSynth
import com.example.data.local.AutomationPointEntity
import com.example.data.local.ClipEntity
import com.example.data.local.MidiNoteEntity
import com.example.data.local.TrackEntity
import com.example.domain.AutomationParam
import com.example.domain.FxPresetLibrary
import com.example.domain.TrackFxSettings
import com.example.domain.TrackType
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCoral
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioHairline
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioRack

@Composable
fun DawTrackMixerPanel(
    tracks: List<TrackEntity>,
    selectedTrackId: Long?,
    onSelectTrack: (Long) -> Unit,
    onUpdateTrack: (TrackEntity) -> Unit,
    onAddTrack: (TrackType) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .background(StudioRack)
            .border(1.dp, StudioHairline)
            .padding(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("TRACK MIXER", style = MaterialTheme.typography.labelSmall, color = StudioAmber, fontWeight = FontWeight.Bold)
            IconButton(
                onClick = { onAddTrack(TrackType.VOCAL_LEAD) },
                modifier = Modifier.size(36.dp).testTag("daw_add_track_button"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add Track", tint = StudioEmerald, modifier = Modifier.size(18.dp))
            }
        }
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            items(tracks, key = { it.id }) { t ->
                val accent = Color(t.colorHex)
                val selected = t.id == selectedTrackId
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (selected) accent.copy(alpha = 0.14f) else StudioObsidian,
                    border = BorderStroke(1.dp, if (selected) accent else StudioHairline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectTrack(t.id) },
                ) {
                    Column(modifier = Modifier.padding(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(modifier = Modifier.size(8.dp).background(accent, RoundedCornerShape(2.dp)))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                t.name,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                "M",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (t.isMuted) StudioCoral else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .clickable { onUpdateTrack(t.copy(isMuted = !t.isMuted)) }
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                            Text(
                                "S",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (t.isSolo) StudioAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .clickable { onUpdateTrack(t.copy(isSolo = !t.isSolo)) }
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                        Slider(
                            value = t.volume,
                            onValueChange = { onUpdateTrack(t.copy(volume = it)) },
                            valueRange = 0f..1.4f,
                            modifier = Modifier.height(22.dp),
                            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Vol ${(t.volume * 100).toInt()}%", fontSize = 9.sp, fontFamily = MonoFontFamily, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Pan ${"%.1f".format(t.pan)}", fontSize = 9.sp, fontFamily = MonoFontFamily, color = StudioCyan)
                            Text(t.outputRouting, fontSize = 9.sp, color = StudioEmerald)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DawRightRackPanel(
    selectedTrack: TrackEntity?,
    onApplyPreset: (trackId: Long, presetId: String, fx: TrackFxSettings, name: String) -> Unit,
    onUpdateTrack: (TrackEntity) -> Unit,
    onOpenFullFxLibrary: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .background(StudioRack)
            .border(1.dp, StudioHairline)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text("INSTRUMENT & FX RACK", style = MaterialTheme.typography.labelSmall, color = StudioCyan, fontWeight = FontWeight.Bold)
        if (selectedTrack == null) {
            Text("Select a track to inspect FX & sends.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Text(selectedTrack.name, style = MaterialTheme.typography.titleSmall, color = Color(selectedTrack.colorHex))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Reverb ${(selectedTrack.reverbMix * 100).toInt()}%", fontSize = 10.sp, fontFamily = MonoFontFamily)
                Text("Delay ${(selectedTrack.delayMix * 100).toInt()}%", fontSize = 10.sp, fontFamily = MonoFontFamily)
            }
            Slider(
                value = selectedTrack.reverbMix,
                onValueChange = { onUpdateTrack(selectedTrack.copy(reverbMix = it)) },
                valueRange = 0f..1f,
                modifier = Modifier.height(22.dp),
                colors = SliderDefaults.colors(thumbColor = StudioCyan, activeTrackColor = StudioCyan),
            )
            Text("Bass ${(selectedTrack.bassEnhance * 100).toInt()}% • Sat ${(selectedTrack.saturationDrive * 100).toInt()}%", fontSize = 10.sp, fontFamily = MonoFontFamily)
            Slider(
                value = selectedTrack.bassEnhance,
                onValueChange = { onUpdateTrack(selectedTrack.copy(bassEnhance = it)) },
                valueRange = 0f..1f,
                modifier = Modifier.height(22.dp),
                colors = SliderDefaults.colors(thumbColor = StudioAmber, activeTrackColor = StudioAmber),
            )
            Text("FX PRESETS", fontSize = 10.sp, color = StudioAmber, fontWeight = FontWeight.Bold)
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(FxPresetLibrary.builtInPresets.take(6), key = { it.id }) { p ->
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = StudioObsidian,
                        border = BorderStroke(1.dp, StudioHairline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onApplyPreset(selectedTrack.id, p.id, p.settings, p.name) }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    ) {
                        Text(p.name, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            OutlinedButton(
                onClick = onOpenFullFxLibrary,
                modifier = Modifier.fillMaxWidth().height(42.dp).testTag("daw_open_fx_library"),
            ) {
                Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("All 11 FX Packs", fontSize = 11.sp)
            }
        }
    }
}

@Composable
fun DawPianoRollEditor(
    track: TrackEntity?,
    notes: List<MidiNoteEntity>,
    bpm: Float,
    onToggleNote: (trackId: Long, pitch: Int, startMs: Long, durationMs: Long, kind: String) -> Unit,
    onClearTrackMidi: (trackId: Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (track == null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Select a track for Piano Roll", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    val stepMs = remember(bpm) { ((60000.0 / bpm.coerceIn(40f, 240f)) / 4.0).toLong().coerceAtLeast(80L) }
    val pitches = remember { listOf(72, 71, 69, 67, 65, 64, 62, 60, 59, 57, 55, 53, 52, 48) }
    val trackNotes = remember(notes, track.id) { notes.filter { it.trackId == track.id } }
    val isDrum = track.trackType == TrackType.DRUMS.name

    Column(modifier = modifier.fillMaxWidth().background(StudioObsidian).padding(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "PIANO ROLL — ${track.name} (${trackNotes.size} notes • 16 steps)",
                style = MaterialTheme.typography.labelSmall,
                color = StudioAmber,
                fontWeight = FontWeight.Bold,
            )
            IconButton(
                onClick = { onClearTrackMidi(track.id) },
                modifier = Modifier.size(34.dp).testTag("piano_roll_clear"),
            ) {
                Icon(Icons.Rounded.Delete, contentDescription = "Clear MIDI", tint = StudioCoral, modifier = Modifier.size(16.dp))
            }
        }
        LazyColumn(modifier = Modifier.fillMaxWidth().height(150.dp)) {
            items(pitches, key = { it }) { pitch ->
                Row(
                    modifier = Modifier.fillMaxWidth().height(20.dp).horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        DrumAndKeyboardSynth.noteName(pitch),
                        fontSize = 9.sp,
                        fontFamily = MonoFontFamily,
                        color = StudioCyan,
                        modifier = Modifier.width(30.dp),
                    )
                    (0 until 16).forEach { step ->
                        val startMs = step * stepMs
                        val active = trackNotes.any { it.pitch == pitch && kotlin.math.abs(it.startMs - startMs) < 80L }
                        val barBeat = step % 4 == 0
                        Box(
                            modifier = Modifier
                                .width(28.dp)
                                .fillMaxHeight()
                                .padding(1.dp)
                                .background(
                                    when {
                                        active -> StudioEmerald
                                        barBeat -> Color(0xFF202533)
                                        else -> Color(0xFF151923)
                                    },
                                    RoundedCornerShape(3.dp),
                                )
                                .clickable {
                                    onToggleNote(track.id, pitch, startMs, stepMs, if (isDrum) "DRUM" else "SYNTH")
                                },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DawAutomationEditor(
    track: TrackEntity?,
    points: List<AutomationPointEntity>,
    onAddPoint: (trackId: Long, paramKey: String, timeMs: Long, value: Float) -> Unit,
    onClearParam: (trackId: Long, paramKey: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (track == null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Select a track for Automation", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    var param by remember { mutableStateOf(AutomationParam.VOLUME) }
    var newVal by remember { mutableFloatStateOf(0.8f) }
    var newTimeSec by remember { mutableFloatStateOf(2.0f) }
    val paramPoints = remember(points, track.id, param) {
        points.filter { it.trackId == track.id && it.paramKey == param.key }.sortedBy { it.timeMs }
    }

    Column(modifier = modifier.fillMaxWidth().background(StudioObsidian).padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            AutomationParam.entries.forEach { p ->
                FilterChip(
                    selected = param == p,
                    onClick = { param = p },
                    label = { Text(p.labelEn, fontSize = 10.sp) },
                )
            }
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .background(Color(0xFF10141D), RoundedCornerShape(8.dp))
                .border(1.dp, StudioHairline, RoundedCornerShape(8.dp)),
        ) {
            val maxTime = maxOf(8000L, (paramPoints.maxOfOrNull { it.timeMs } ?: 8000L))
            if (paramPoints.isNotEmpty()) {
                val path = Path()
                paramPoints.forEachIndexed { idx, pt ->
                    val x = (pt.timeMs.toFloat() / maxTime.toFloat()).coerceIn(0f, 1f) * size.width
                    val y = (1f - pt.value.coerceIn(0f, 1f)) * (size.height - 12f) + 6f
                    if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    drawCircle(StudioAmber, radius = 5f, center = Offset(x, y))
                }
                drawPath(path, color = StudioCyan, style = Stroke(width = 3f))
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text("t=${"%.1f".format(newTimeSec)}s • val=${(newVal * 100).toInt()}%", fontSize = 10.sp, fontFamily = MonoFontFamily)
                Row {
                    Slider(value = newTimeSec, onValueChange = { newTimeSec = it }, valueRange = 0f..16f, modifier = Modifier.weight(1f).height(20.dp))
                    Slider(value = newVal, onValueChange = { newVal = it }, valueRange = 0f..1f, modifier = Modifier.weight(1f).height(20.dp))
                }
            }
            OutlinedButton(
                onClick = { onAddPoint(track.id, param.key, (newTimeSec * 1000f).toLong(), newVal) },
                modifier = Modifier.height(42.dp).testTag("automation_add_point"),
            ) { Text("+ Point", fontSize = 11.sp) }
            IconButton(onClick = { onClearParam(track.id, param.key) }) {
                Icon(Icons.Rounded.Delete, contentDescription = "Clear automation", tint = StudioCoral, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
fun DawWaveEditorPanel(
    clip: ClipEntity?,
    onUpdateClip: (ClipEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (clip == null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Select an audio clip on the Playlist to open Wave Editor.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
        }
        return
    }
    val peaks = remember(clip.waveformCsv) {
        clip.waveformCsv.split(",").mapNotNull { it.toFloatOrNull() }.ifEmpty { List(48) { 0.35f } }
    }
    Column(modifier = modifier.fillMaxWidth().background(StudioObsidian).padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("WAVE EDITOR — ${clip.name} (Gain ${(clip.gain * 100).toInt()}% • Fade In ${clip.fadeInMs}ms • Out ${clip.fadeOutMs}ms)", fontSize = 10.sp, fontFamily = MonoFontFamily, color = StudioEmerald)
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .background(Color(0xFF10141D), RoundedCornerShape(8.dp))
                .border(1.dp, StudioHairline, RoundedCornerShape(8.dp)),
        ) {
            val midY = size.height / 2f
            val stepX = size.width / peaks.size.coerceAtLeast(1).toFloat()
            peaks.forEachIndexed { idx, amp ->
                val x = idx * stepX + stepX / 2f
                val h = amp.coerceIn(0.05f, 1f) * midY * 0.9f
                drawLine(StudioCyan, Offset(x, midY - h), Offset(x, midY + h), strokeWidth = (stepX * 0.6f).coerceAtLeast(2f))
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Gain", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Slider(value = clip.gain, onValueChange = { onUpdateClip(clip.copy(gain = it)) }, valueRange = 0.1f..1.8f, modifier = Modifier.height(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Fade In", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Slider(value = clip.fadeInMs.toFloat(), onValueChange = { onUpdateClip(clip.copy(fadeInMs = it.toLong())) }, valueRange = 0f..1500f, modifier = Modifier.height(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Fade Out", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Slider(value = clip.fadeOutMs.toFloat(), onValueChange = { onUpdateClip(clip.copy(fadeOutMs = it.toLong())) }, valueRange = 0f..1500f, modifier = Modifier.height(20.dp))
            }
        }
    }
}
