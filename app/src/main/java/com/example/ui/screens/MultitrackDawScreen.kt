package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Piano
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Redo
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.DrumPadKind
import com.example.data.local.AutomationPointEntity
import com.example.data.local.ClipEntity
import com.example.data.local.MidiNoteEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.TrackEntity
import com.example.domain.DawEditorMode
import com.example.domain.DawPortraitPanel
import com.example.domain.ExportFormat
import com.example.domain.ExportResult
import com.example.domain.ExportTarget
import com.example.domain.MeterLevels
import com.example.domain.TrackFxSettings
import com.example.domain.TrackType
import com.example.ui.components.StereoVuMeter
import com.example.ui.components.StudioRackCard
import com.example.ui.components.WaveformCanvas
import com.example.ui.components.formatTimeMs
import com.example.ui.screens.daw.DawAutomationEditor
import com.example.ui.screens.daw.DawInstrumentsPadPanel
import com.example.ui.screens.daw.DawPianoRollEditor
import com.example.ui.screens.daw.DawRightRackPanel
import com.example.ui.screens.daw.DawTrackMixerPanel
import com.example.ui.screens.daw.DawWaveEditorPanel
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCoral
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioHairline
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioRack

@Composable
fun MultitrackDawScreen(
    project: ProjectEntity?,
    tracks: List<TrackEntity>,
    clips: List<ClipEntity>,
    selectedClipId: Long?,
    isPlaying: Boolean,
    playheadMs: Long,
    totalDurationMs: Long,
    meterLevels: MeterLevels,
    canUndo: Boolean,
    canRedo: Boolean,
    lastExportResult: ExportResult?,
    onTogglePlayback: () -> Unit,
    onSeek: (Long) -> Unit,
    onSetLooping: (Boolean) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onSelectClip: (Long) -> Unit,
    onUpdateTrack: (TrackEntity, Boolean) -> Unit,
    onUpdateClip: (ClipEntity, Boolean) -> Unit,
    onUpdateProjectMaster: (ProjectEntity) -> Unit,
    onSplitClip: () -> Unit,
    onDuplicateClip: () -> Unit,
    onDeleteClip: () -> Unit,
    onNudgeClip: (Long) -> Unit,
    onRestoreOriginal: (Long) -> Unit,
    onAddTrack: (TrackType) -> Unit,
    onAddMarker: (Long, String) -> Unit,
    onExport: (ExportFormat, ExportTarget, Int, Int) -> Unit,
    onBuildShareIntent: (String, String) -> Intent,
    onLoadReferenceSession: () -> Unit,
    // V4.2 extensions with sensible defaults
    isTr: Boolean = true,
    midiNotes: List<MidiNoteEntity> = emptyList(),
    automationPoints: List<AutomationPointEntity> = emptyList(),
    metronomeEnabled: Boolean = false,
    onStopPlayback: () -> Unit = onTogglePlayback,
    onRewind: () -> Unit = { onSeek(0L) },
    onToggleMetronome: () -> Unit = {},
    onUpdateBpm: (Float) -> Unit = {},
    onToggleMidiNote: (Long, Int, Long, Long, String) -> Unit = { _, _, _, _, _ -> },
    onClearTrackMidi: (Long) -> Unit = {},
    onTriggerKey: (Int, Boolean, Float) -> Unit = { _, _, _ -> },
    onTriggerDrum: (DrumPadKind, Boolean, Float) -> Unit = { _, _, _ -> },
    onAddAutomationPoint: (Long, String, Long, Float) -> Unit = { _, _, _, _ -> },
    onClearAutomation: (Long, String) -> Unit = { _, _ -> },
    onApplyFxPreset: (Long, String, TrackFxSettings, String) -> Unit = { _, _, _, _ -> },
    onOpenFxLibrary: () -> Unit = {},
) {
    if (project == null) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            StudioRackCard(borderColor = StudioAmber.copy(alpha = 0.45f)) {
                Text(
                    if (isTr) "Aktif Proje Yok" else "No Active Project",
                    style = MaterialTheme.typography.titleLarge,
                    color = StudioAmber,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    if (isTr)
                        "Çok kanallı FL-tarzı DAW'ı açmak için referans oturumu yükleyin veya yeni proje oluşturun."
                    else
                        "Load the playable reference session or create a project to open the responsive DAW.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = onLoadReferenceSession,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("daw_empty_load_ref"),
                    colors = ButtonDefaults.buttonColors(containerColor = StudioCyan, contentColor = StudioObsidian),
                ) {
                    Text(if (isTr) "Referans Oturumu Yükle" else "Load Reference Session", fontWeight = FontWeight.Bold)
                }
            }
        }
        return
    }

    var loopEnabled by remember { mutableStateOf(false) }
    var snapToGrid by remember { mutableStateOf(true) }
    var zoomPxPerSec by remember { mutableFloatStateOf(72f) }
    var selectedTrackId by remember(tracks) { mutableStateOf(tracks.firstOrNull()?.id) }
    var editorMode by remember { mutableStateOf(DawEditorMode.PIANO_ROLL) }
    var portraitPanel by remember { mutableStateOf(DawPortraitPanel.PLAYLIST) }
    var showKeyboardDrawer by remember { mutableStateOf(false) }
    var isRecordingMidi by remember { mutableStateOf(false) }

    val selectedTrack = tracks.firstOrNull { it.id == selectedTrackId } ?: tracks.firstOrNull()
    val selectedClip = clips.firstOrNull { it.id == selectedClipId }
    val snapStepMs = remember(project.bpm) { ((60000.0 / project.bpm.coerceIn(40f, 240f)) / 2.0).toLong().coerceAtLeast(100L) }

    Column(modifier = Modifier.fillMaxSize().background(StudioObsidian)) {
        // Top Compact Utility Bar (Undo/Redo/Split/Dup/Del/Zoom/Snap/Keys)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(StudioRack)
                .border(1.dp, StudioHairline)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            IconButton(onClick = onUndo, enabled = canUndo, modifier = Modifier.size(40.dp).testTag("daw_undo")) {
                Icon(Icons.Rounded.Undo, contentDescription = "Undo", tint = if (canUndo) StudioCyan else Color.Gray, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onRedo, enabled = canRedo, modifier = Modifier.size(40.dp).testTag("daw_redo")) {
                Icon(Icons.Rounded.Redo, contentDescription = "Redo", tint = if (canRedo) StudioCyan else Color.Gray, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onSplitClip, enabled = selectedClip != null, modifier = Modifier.size(40.dp).testTag("daw_split")) {
                Icon(Icons.Rounded.ContentCut, contentDescription = "Split clip", tint = if (selectedClip != null) StudioAmber else Color.Gray, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onDuplicateClip, enabled = selectedClip != null, modifier = Modifier.size(40.dp).testTag("daw_duplicate")) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate clip", tint = if (selectedClip != null) StudioEmerald else Color.Gray, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onDeleteClip, enabled = selectedClip != null, modifier = Modifier.size(40.dp).testTag("daw_delete")) {
                Icon(Icons.Rounded.Delete, contentDescription = "Delete clip", tint = if (selectedClip != null) StudioCoral else Color.Gray, modifier = Modifier.size(18.dp))
            }
            FilterChip(
                selected = snapToGrid,
                onClick = { snapToGrid = !snapToGrid },
                label = { Text("Snap", fontSize = 10.sp) },
                modifier = Modifier.testTag("daw_snap_toggle"),
            )
            FilterChip(
                selected = showKeyboardDrawer,
                onClick = { showKeyboardDrawer = !showKeyboardDrawer },
                label = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Piano, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(if (isTr) "Tuş & Pad" else "Keys & Pads", fontSize = 10.sp)
                    }
                },
                modifier = Modifier.testTag("daw_toggle_keyboard"),
            )
            OutlinedButton(
                onClick = { zoomPxPerSec = if (zoomPxPerSec >= 110f) 48f else zoomPxPerSec + 28f },
                modifier = Modifier.height(34.dp),
            ) {
                Text("${zoomPxPerSec.toInt()}px/s", fontSize = 10.sp, fontFamily = MonoFontFamily)
            }
            OutlinedButton(
                onClick = { onAddMarker(playheadMs, "Bar ${((playheadMs / 2000L) + 1)}") },
                modifier = Modifier.height(34.dp).testTag("daw_add_marker"),
            ) {
                Text("+ Marker", fontSize = 10.sp)
            }
        }

        // Responsive Workspace Body
        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val isLandscapeWide = maxWidth >= 700.dp

            if (isLandscapeWide) {
                // FL Studio Mobile-inspired 3-Column Landscape Workstation
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        // Left: Track Mixer
                        DawTrackMixerPanel(
                            tracks = tracks,
                            selectedTrackId = selectedTrack?.id,
                            onSelectTrack = { selectedTrackId = it },
                            onUpdateTrack = { onUpdateTrack(it, false) },
                            onAddTrack = onAddTrack,
                            modifier = Modifier.width(196.dp).fillMaxHeight(),
                        )
                        // Center: Playlist Timeline
                        PlaylistTimelinePanel(
                            project = project,
                            tracks = tracks,
                            clips = clips,
                            midiNotes = midiNotes,
                            selectedClipId = selectedClipId,
                            playheadMs = playheadMs,
                            zoomPxPerSec = zoomPxPerSec,
                            snapStepMs = if (snapToGrid) snapStepMs else 50L,
                            onSelectClip = onSelectClip,
                            onSelectTrack = { selectedTrackId = it },
                            onSeek = onSeek,
                            onNudgeClip = onNudgeClip,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                        // Right: Instrument & FX Rack
                        DawRightRackPanel(
                            selectedTrack = selectedTrack,
                            onApplyPreset = onApplyFxPreset,
                            onUpdateTrack = { onUpdateTrack(it, false) },
                            onOpenFullFxLibrary = onOpenFxLibrary,
                            modifier = Modifier.width(196.dp).fillMaxHeight(),
                        )
                    }

                    // Lower Editor Mode Strip + Active Editor
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(StudioRack)
                            .border(1.dp, StudioHairline)
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        DawEditorMode.entries.forEach { mode ->
                            FilterChip(
                                selected = editorMode == mode,
                                onClick = { editorMode = mode },
                                label = { Text(if (isTr) mode.labelTr else mode.labelEn, fontSize = 10.sp) },
                                modifier = Modifier.testTag("daw_editor_${mode.name.lowercase()}"),
                            )
                        }
                    }
                    when (editorMode) {
                        DawEditorMode.PIANO_ROLL -> DawPianoRollEditor(
                            track = selectedTrack,
                            notes = midiNotes,
                            bpm = project.bpm,
                            onToggleNote = onToggleMidiNote,
                            onClearTrackMidi = onClearTrackMidi,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        DawEditorMode.AUTOMATION -> DawAutomationEditor(
                            track = selectedTrack,
                            points = automationPoints,
                            onAddPoint = onAddAutomationPoint,
                            onClearParam = onClearAutomation,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        DawEditorMode.WAVE_EDITOR -> DawWaveEditorPanel(
                            clip = selectedClip,
                            onUpdateClip = { onUpdateClip(it, false) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        DawEditorMode.MIXER -> DawTrackMixerPanel(
                            tracks = tracks,
                            selectedTrackId = selectedTrack?.id,
                            onSelectTrack = { selectedTrackId = it },
                            onUpdateTrack = { onUpdateTrack(it, false) },
                            onAddTrack = onAddTrack,
                            modifier = Modifier.fillMaxWidth().height(175.dp),
                        )
                    }
                }
            } else {
                // Portrait Switchable Panels (clean & spacious on phones)
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(StudioRack)
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        DawPortraitPanel.entries.forEach { tab ->
                            FilterChip(
                                selected = portraitPanel == tab,
                                onClick = { portraitPanel = tab },
                                label = { Text(if (isTr) tab.labelTr else tab.labelEn, fontSize = 11.sp) },
                                modifier = Modifier.testTag("daw_portrait_${tab.name.lowercase()}"),
                            )
                        }
                    }

                    when (portraitPanel) {
                        DawPortraitPanel.PLAYLIST -> Column(modifier = Modifier.weight(1f)) {
                            PlaylistTimelinePanel(
                                project = project,
                                tracks = tracks,
                                clips = clips,
                                midiNotes = midiNotes,
                                selectedClipId = selectedClipId,
                                playheadMs = playheadMs,
                                zoomPxPerSec = zoomPxPerSec,
                                snapStepMs = if (snapToGrid) snapStepMs else 50L,
                                onSelectClip = onSelectClip,
                                onSelectTrack = { selectedTrackId = it },
                                onSeek = onSeek,
                                onNudgeClip = onNudgeClip,
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                            )
                            DawWaveEditorPanel(
                                clip = selectedClip,
                                onUpdateClip = { onUpdateClip(it, false) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        DawPortraitPanel.MIXER -> DawTrackMixerPanel(
                            tracks = tracks,
                            selectedTrackId = selectedTrack?.id,
                            onSelectTrack = { selectedTrackId = it },
                            onUpdateTrack = { onUpdateTrack(it, false) },
                            onAddTrack = onAddTrack,
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                        )
                        DawPortraitPanel.RACK -> DawRightRackPanel(
                            selectedTrack = selectedTrack,
                            onApplyPreset = onApplyFxPreset,
                            onUpdateTrack = { onUpdateTrack(it, false) },
                            onOpenFullFxLibrary = onOpenFxLibrary,
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                        )
                        DawPortraitPanel.PIANO_ROLL -> Column(modifier = Modifier.weight(1f)) {
                            DawPianoRollEditor(
                                track = selectedTrack,
                                notes = midiNotes,
                                bpm = project.bpm,
                                onToggleNote = onToggleMidiNote,
                                onClearTrackMidi = onClearTrackMidi,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(6.dp))
                            DawAutomationEditor(
                                track = selectedTrack,
                                points = automationPoints,
                                onAddPoint = onAddAutomationPoint,
                                onClearParam = onClearAutomation,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        DawPortraitPanel.PADS -> DawInstrumentsPadPanel(
                            isTr = isTr,
                            isRecordingMidi = isRecordingMidi,
                            onToggleRecordMidi = { isRecordingMidi = !isRecordingMidi },
                            onTriggerKey = onTriggerKey,
                            onTriggerDrum = onTriggerDrum,
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                        )
                    }
                }
            }
        }

        // Collapsible Keyboard & Drum Pads Drawer (when toggled in Landscape or Portrait)
        if (showKeyboardDrawer && portraitPanel != DawPortraitPanel.PADS) {
            DawInstrumentsPadPanel(
                isTr = isTr,
                isRecordingMidi = isRecordingMidi,
                onToggleRecordMidi = { isRecordingMidi = !isRecordingMidi },
                onTriggerKey = onTriggerKey,
                onTriggerDrum = onTriggerDrum,
            )
        }

        // Bottom Master Transport Bar (Play/Pause, Stop, Rewind, Loop, Metronome, BPM, Position, Master VU)
        Surface(
            color = StudioRack,
            border = BorderStroke(1.dp, StudioHairline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onRewind, modifier = Modifier.size(42.dp).testTag("daw_rewind")) {
                            Icon(Icons.Rounded.FastRewind, contentDescription = "Rewind", tint = StudioCyan)
                        }
                        Button(
                            onClick = onTogglePlayback,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isPlaying) StudioCoral else StudioEmerald,
                                contentColor = StudioObsidian,
                            ),
                            modifier = Modifier.height(42.dp).testTag("daw_play_pause"),
                        ) {
                            Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = "Play/Pause")
                        }
                        IconButton(onClick = onStopPlayback, modifier = Modifier.size(42.dp).testTag("daw_stop")) {
                            Icon(Icons.Rounded.Stop, contentDescription = "Stop", tint = MaterialTheme.colorScheme.onSurface)
                        }
                        IconButton(
                            onClick = {
                                loopEnabled = !loopEnabled
                                onSetLooping(loopEnabled)
                            },
                            modifier = Modifier.size(40.dp).testTag("daw_loop"),
                        ) {
                            Icon(Icons.Rounded.Loop, contentDescription = "Loop", tint = if (loopEnabled) StudioAmber else Color.Gray)
                        }
                        IconButton(
                            onClick = onToggleMetronome,
                            modifier = Modifier.size(40.dp).testTag("daw_metronome"),
                        ) {
                            Icon(Icons.Rounded.Timer, contentDescription = "Metronome", tint = if (metronomeEnabled) StudioCyan else Color.Gray)
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = StudioObsidian,
                            border = BorderStroke(1.dp, StudioHairline),
                            modifier = Modifier
                                .clickable { onUpdateBpm(if (project.bpm >= 180f) 90f else project.bpm + 2f) }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .testTag("daw_bpm_badge"),
                        ) {
                            Text("${project.bpm.toInt()} BPM", fontSize = 11.sp, fontFamily = MonoFontFamily, color = StudioAmber, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            "${formatTimeMs(playheadMs)} / ${formatTimeMs(totalDurationMs)}",
                            fontSize = 10.sp,
                            fontFamily = MonoFontFamily,
                            color = StudioCyan,
                        )
                    }
                }
                Spacer(Modifier.height(3.dp))
                StereoVuMeter(meterLevels, modifier = Modifier.fillMaxWidth().height(12.dp))
            }
        }
    }
}

@Composable
private fun PlaylistTimelinePanel(
    project: ProjectEntity,
    tracks: List<TrackEntity>,
    clips: List<ClipEntity>,
    midiNotes: List<MidiNoteEntity>,
    selectedClipId: Long?,
    playheadMs: Long,
    zoomPxPerSec: Float,
    snapStepMs: Long,
    onSelectClip: (Long) -> Unit,
    onSelectTrack: (Long) -> Unit,
    onSeek: (Long) -> Unit,
    onNudgeClip: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hScroll = rememberScrollState()
    val maxSec = maxOf(
        20f,
        ((clips.maxOfOrNull { it.startMs + (it.sourceDurationMs - it.trimStartMs - it.trimEndMs) } ?: 0L) / 1000f) + 4f,
    )
    val timelineWidthDp = (maxSec * zoomPxPerSec).dp

    Column(modifier = modifier.background(StudioObsidian).border(1.dp, StudioHairline)) {
        // Bar/Beat Ruler + Markers
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .background(Color(0xFF141822))
                .horizontalScroll(hScroll),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.width(timelineWidthDp).fillMaxHeight()) {
                val secCount = maxSec.toInt()
                Row {
                    (0 until secCount).forEach { s ->
                        Box(
                            modifier = Modifier
                                .width(zoomPxPerSec.dp)
                                .fillMaxHeight()
                                .border(0.5.dp, StudioHairline)
                                .clickable { onSeek(s * 1000L) }
                                .padding(start = 4.dp, top = 4.dp),
                        ) {
                            Text("${s}s", fontSize = 9.sp, fontFamily = MonoFontFamily, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                // Playhead marker dot
                val playX = ((playheadMs / 1000f) * zoomPxPerSec).dp
                Box(
                    modifier = Modifier
                        .padding(start = playX)
                        .width(2.dp)
                        .fillMaxHeight()
                        .background(StudioAmber),
                )
            }
        }

        // Section Markers Chip Row
        if (project.markersCsv.isNotBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                project.markersCsv.split(",").filter { it.isNotBlank() }.forEach { mk ->
                    Surface(shape = RoundedCornerShape(4.dp), color = StudioAmber.copy(alpha = 0.16f)) {
                        Text(mk, fontSize = 9.sp, color = StudioAmber, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                }
            }
        }

        // Clip Nudge Helpers (when a clip is selected)
        if (selectedClipId != null) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Nudge Clip:", fontSize = 10.sp, color = StudioAmber)
                OutlinedButton(onClick = { onNudgeClip(-snapStepMs) }, modifier = Modifier.height(30.dp)) {
                    Text("-${snapStepMs}ms", fontSize = 10.sp)
                }
                OutlinedButton(onClick = { onNudgeClip(snapStepMs) }, modifier = Modifier.height(30.dp)) {
                    Text("+${snapStepMs}ms", fontSize = 10.sp)
                }
            }
        }

        // Track Lanes with Audio Waveform Clips + MIDI Pattern Badges
        LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
            items(tracks, key = { it.id }) { track ->
                val accent = Color(track.colorHex)
                val trackClips = clips.filter { it.trackId == track.id }
                val noteCount = midiNotes.count { it.trackId == track.id }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectTrack(track.id) }
                        .border(0.5.dp, StudioHairline)
                        .padding(vertical = 3.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(8.dp).background(accent, RoundedCornerShape(2.dp)))
                            Spacer(Modifier.width(6.dp))
                            Text(track.name, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (noteCount > 0) {
                            Text("MIDI: $noteCount", fontSize = 9.sp, fontFamily = MonoFontFamily, color = StudioEmerald)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .horizontalScroll(hScroll),
                    ) {
                        Box(modifier = Modifier.width(timelineWidthDp).fillMaxHeight()) {
                            trackClips.forEach { clip ->
                                val durSec = ((clip.sourceDurationMs - clip.trimStartMs - clip.trimEndMs).coerceAtLeast(300L)) / 1000f
                                val startDp = ((clip.startMs / 1000f) * zoomPxPerSec).dp
                                val widthDp = (durSec * zoomPxPerSec).coerceAtLeast(52f).dp
                                val isSel = clip.id == selectedClipId
                                val peaks = remember(clip.waveformCsv) {
                                    clip.waveformCsv.split(",").mapNotNull { it.toFloatOrNull() }.ifEmpty { List(24) { 0.4f } }
                                }
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = accent.copy(alpha = if (isSel) 0.30f else 0.16f),
                                    border = BorderStroke(if (isSel) 2.dp else 1.dp, accent),
                                    modifier = Modifier
                                        .padding(start = startDp, top = 2.dp, bottom = 2.dp)
                                        .width(widthDp)
                                        .fillMaxHeight()
                                        .clickable { onSelectClip(clip.id); onSelectTrack(track.id) }
                                        .testTag("playlist_clip_${clip.id}"),
                                ) {
                                    Box(modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp)) {
                                        WaveformCanvas(
                                            peaks = peaks,
                                            waveColor = accent.copy(alpha = 0.85f),
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                        Text(
                                            clip.name,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(top = 2.dp),
                                        )
                                    }
                                }
                            }
                            // Playhead vertical line
                            val playX = ((playheadMs / 1000f) * zoomPxPerSec).dp
                            Box(
                                modifier = Modifier
                                    .padding(start = playX)
                                    .width(2.dp)
                                    .fillMaxHeight()
                                    .background(StudioAmber),
                            )
                        }
                    }
                }
            }
        }
    }
}
