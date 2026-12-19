package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ClipEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.TrackEntity
import com.example.domain.ExportFormat
import com.example.domain.ExportResult
import com.example.domain.ExportTarget
import com.example.domain.MeterLevels
import com.example.domain.TrackType
import com.example.ui.components.StereoVuMeter
import com.example.ui.components.StudioRackCard
import com.example.ui.components.WaveformCanvas
import com.example.ui.components.formatTimeMs
import com.example.ui.components.parseWaveformCsv
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StudioAbyss
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioBevel
import com.example.ui.theme.StudioCoral
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioHairline
import com.example.ui.theme.StudioModule
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioRack
import kotlin.math.max

@OptIn(ExperimentalMaterial3Api::class)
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
    onSelectClip: (Long?) -> Unit,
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
) {
    val context = LocalContext.current
    var loopEnabled by remember { mutableStateOf(false) }
    var snapToGrid by remember { mutableStateOf(true) }
    var zoomPxPerSec by remember { mutableFloatStateOf(46f) }
    var fxSheetTrack by remember { mutableStateOf<TrackEntity?>(null) }
    var showExportSheet by remember { mutableStateOf(false) }

    val timelineDurationMs = max(
        12_000L,
        max(
            totalDurationMs,
            clips.maxOfOrNull { it.startMs + (it.sourceDurationMs - it.trimStartMs - it.trimEndMs).coerceAtLeast(1000L) } ?: 12_000L,
        )
    )
    val timelineScroll = rememberScrollState()
    val selectedClip = clips.firstOrNull { it.id == selectedClipId }

    Column(modifier = Modifier.fillMaxSize()) {
        // Sticky Transport & VU Meter Bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = StudioRack,
            border = BorderStroke(1.dp, StudioHairline),
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onSeek(0L) }) {
                            Icon(Icons.Rounded.FastRewind, contentDescription = "Rewind to start", tint = MaterialTheme.colorScheme.onSurface)
                        }
                        Surface(
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("daw_play_pause_button"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (isPlaying) StudioAmber else StudioEmerald,
                            onClick = onTogglePlayback,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isPlaying) "Pause playback" else "Play mix",
                                    tint = StudioObsidian,
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                loopEnabled = !loopEnabled
                                onSetLooping(loopEnabled)
                            }
                        ) {
                            Icon(
                                Icons.Rounded.Loop,
                                contentDescription = "Toggle loop playback",
                                tint = if (loopEnabled) StudioCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = formatTimeMs(playheadMs),
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                            color = StudioCyan,
                        )
                        Text(
                            text = "/ ${formatTimeMs(timelineDurationMs)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onUndo, enabled = canUndo, modifier = Modifier.testTag("daw_undo_button")) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Undo,
                                contentDescription = "Undo",
                                tint = if (canUndo) StudioAmber else StudioBevel,
                            )
                        }
                        IconButton(onClick = onRedo, enabled = canRedo, modifier = Modifier.testTag("daw_redo_button")) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Redo,
                                contentDescription = "Redo",
                                tint = if (canRedo) StudioAmber else StudioBevel,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    StereoVuMeter(levels = meterLevels, modifier = Modifier.weight(1f))
                    Text(
                        text = if (meterLevels.limiterReductionDb < -0.2f) "GR ${"%.1f".format(meterLevels.limiterReductionDb)} dB" else "0.0 dB GR",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = if (meterLevels.limiterReductionDb < -2f) StudioAmber else StudioEmerald,
                    )
                    Button(
                        onClick = { showExportSheet = true },
                        modifier = Modifier.testTag("daw_open_export_button"),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StudioAmber,
                            contentColor = StudioObsidian,
                        ),
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Export", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (project == null) {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                StudioRackCard {
                    Text("No active DAW session", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Create a project or load the playable reference beat & vocal kit to start multitrack editing.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = onLoadReferenceSession,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = StudioAmber, contentColor = StudioObsidian),
                    ) {
                        Text("Load Playable Reference Session", fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Playhead Scrub, Snap-to-Grid, Zoom & Markers Bar
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text("SCRUB", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Slider(
                                value = (playheadMs.toFloat() / timelineDurationMs.toFloat()).coerceIn(0f, 1f),
                                onValueChange = {
                                    val rawMs = (it * timelineDurationMs).toLong()
                                    val gridMs = if (snapToGrid && project.bpm > 30f) (60000f / project.bpm).toLong().coerceAtLeast(100L) else 1L
                                    onSeek((rawMs / gridMs) * gridMs)
                                },
                                modifier = Modifier.weight(1f),
                                colors = SliderDefaults.colors(thumbColor = StudioCyan, activeTrackColor = StudioCyan),
                            )
                            FilterChip(
                                selected = snapToGrid,
                                onClick = { snapToGrid = !snapToGrid },
                                label = { Text("Snap", style = MaterialTheme.typography.labelSmall) },
                            )
                            listOf(34f to "1x", 56f to "1.6x", 84f to "2.5x").forEach { (px, label) ->
                                FilterChip(
                                    selected = zoomPxPerSec == px,
                                    onClick = { zoomPxPerSec = px },
                                    label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                )
                            }
                        }
                        val markers = remember(project.markersCsv) {
                            if (project.markersCsv.isBlank()) emptyList()
                            else project.markersCsv.split("|").mapNotNull { entry ->
                                val parts = entry.split(":", limit = 2)
                                if (parts.size == 2) parts[0].toLongOrNull()?.let { it to parts[1] } else null
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val label = "M${markers.size + 1}"
                                    onAddMarker(playheadMs, label)
                                },
                                modifier = Modifier.testTag("daw_add_marker_button"),
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Marker")
                            }
                            markers.forEach { (tMs, lbl) ->
                                FilterChip(
                                    selected = false,
                                    onClick = { onSeek(tMs) },
                                    label = { Text("$lbl @ ${formatTimeMs(tMs)}", fontFamily = MonoFontFamily) },
                                )
                            }
                        }
                    }
                }

                // Multitrack Lanes
                items(tracks, key = { it.id }) { track ->
                    val trackColor = Color(track.colorHex)
                    val trackClips = clips.filter { it.trackId == track.id }
                    val timelineWidthDp = ((timelineDurationMs / 1000f) * zoomPxPerSec).coerceAtLeast(320f).dp

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = StudioModule,
                        border = BorderStroke(1.dp, StudioHairline),
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            // Track Header Strip
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Box(
                                        modifier = Modifier
                                            .width(4.dp)
                                            .height(28.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(trackColor)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text("${track.name} [${track.groupName}]", style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            "Vol ${(track.volume * 100).toInt()}% • ${if (track.pan < -0.05f) "L${(-track.pan * 100).toInt()}" else if (track.pan > 0.05f) "R${(track.pan * 100).toInt()}" else "C"} • ${track.outputRouting}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    ToggleBadge(
                                        text = "M",
                                        active = track.isMuted,
                                        activeColor = StudioCoral,
                                        onClick = { onUpdateTrack(track.copy(isMuted = !track.isMuted), false) },
                                    )
                                    ToggleBadge(
                                        text = "S",
                                        active = track.isSolo,
                                        activeColor = StudioAmber,
                                        onClick = { onUpdateTrack(track.copy(isSolo = !track.isSolo), false) },
                                    )
                                    IconButton(
                                        onClick = { fxSheetTrack = track },
                                        modifier = Modifier.testTag("track_fx_button_${track.id}"),
                                    ) {
                                        Icon(Icons.Rounded.Tune, contentDescription = "Open track FX", tint = trackColor, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }

                            Spacer(Modifier.height(6.dp))

                            // Scrollable Waveform Clip Lane
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(70.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(StudioAbyss)
                                    .horizontalScroll(timelineScroll)
                            ) {
                                Box(modifier = Modifier.width(timelineWidthDp).height(70.dp)) {
                                    // Global Playhead Line
                                    val phX = ((playheadMs / 1000f) * zoomPxPerSec).dp
                                    Box(
                                        modifier = Modifier
                                            .offset(x = phX)
                                            .width(2.dp)
                                            .height(70.dp)
                                            .background(StudioCyan.copy(alpha = 0.85f))
                                    )

                                    if (trackClips.isEmpty()) {
                                        Text(
                                            text = "Empty lane — import audio or record vocal",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = StudioBevel,
                                            modifier = Modifier.align(Alignment.CenterStart).padding(start = 12.dp),
                                        )
                                    } else {
                                        trackClips.forEach { clip ->
                                            val visDurMs = (clip.sourceDurationMs - clip.trimStartMs - clip.trimEndMs).coerceAtLeast(300L)
                                            val leftDp = ((clip.startMs / 1000f) * zoomPxPerSec).dp
                                            val widthDp = ((visDurMs / 1000f) * zoomPxPerSec).coerceAtLeast(52f).dp
                                            val isSelected = clip.id == selectedClipId
                                            val peaks = remember(clip.waveformCsv) { parseWaveformCsv(clip.waveformCsv) }

                                            Surface(
                                                modifier = Modifier
                                                    .offset(x = leftDp)
                                                    .width(widthDp)
                                                    .height(66.dp)
                                                    .padding(vertical = 2.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable { onSelectClip(if (isSelected) null else clip.id) }
                                                    .testTag("daw_clip_${clip.id}"),
                                                shape = RoundedCornerShape(8.dp),
                                                color = trackColor.copy(alpha = if (isSelected) 0.28f else 0.14f),
                                                border = BorderStroke(
                                                    width = if (isSelected) 2.dp else 1.dp,
                                                    color = if (isSelected) Color.White else trackColor.copy(alpha = 0.55f),
                                                ),
                                            ) {
                                                Box {
                                                    WaveformCanvas(
                                                        peaks = peaks,
                                                        waveColor = trackColor,
                                                        modifier = Modifier.fillMaxSize().padding(top = 14.dp, bottom = 2.dp),
                                                    )
                                                    Text(
                                                        text = clip.name + (if (clip.isAlignedCopy) " [SYNC]" else ""),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = Color.White,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .background(StudioObsidian.copy(alpha = 0.58f))
                                                            .padding(horizontal = 6.dp, vertical = 1.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Selected Clip Editor Panel
                if (selectedClip != null) {
                    item {
                        StudioRackCard(borderColor = StudioCyan.copy(alpha = 0.5f)) {
                            Text(
                                "CLIP EDIT: ${selectedClip.name}",
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(onClick = onSplitClip, modifier = Modifier.testTag("clip_split_button")) {
                                    Icon(Icons.Rounded.ContentCut, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Split")
                                }
                                OutlinedButton(onClick = onDuplicateClip, modifier = Modifier.testTag("clip_duplicate_button")) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Dup")
                                }
                                OutlinedButton(onClick = { onNudgeClip(-50L) }) { Text("-50ms") }
                                OutlinedButton(onClick = { onNudgeClip(+50L) }) { Text("+50ms") }
                                if (selectedClip.isAlignedCopy) {
                                    OutlinedButton(onClick = { onRestoreOriginal(selectedClip.id) }) {
                                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Orig")
                                    }
                                }
                                OutlinedButton(
                                    onClick = onDeleteClip,
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = StudioCoral),
                                    border = BorderStroke(1.dp, StudioCoral.copy(alpha = 0.5f)),
                                ) {
                                    Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Del")
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            DawSlider("Clip Gain", selectedClip.gain, 0f..1.6f, "${(selectedClip.gain * 100).toInt()}%", StudioAmber) {
                                onUpdateClip(selectedClip.copy(gain = it), false)
                            }
                            DawSlider("Fade In", selectedClip.fadeInMs.toFloat(), 0f..1500f, "${selectedClip.fadeInMs} ms", StudioCyan) {
                                onUpdateClip(selectedClip.copy(fadeInMs = it.toLong()), false)
                            }
                            DawSlider("Fade Out", selectedClip.fadeOutMs.toFloat(), 0f..1500f, "${selectedClip.fadeOutMs} ms", StudioCyan) {
                                onUpdateClip(selectedClip.copy(fadeOutMs = it.toLong()), false)
                            }
                        }
                    }
                }

                // Master Bus & Limiter Strip
                item {
                    StudioRackCard(borderColor = StudioAmber.copy(alpha = 0.3f)) {
                        Text("Master Bus & Limiter", style = MaterialTheme.typography.titleSmall, color = StudioAmber)
                        Spacer(Modifier.height(6.dp))
                        DawSlider("Master Gain", project.masterGain, 0f..1.5f, "${(project.masterGain * 100).toInt()}%", StudioAmber) {
                            onUpdateProjectMaster(project.copy(masterGain = it))
                        }
                        DawSlider("Master Tempo Ratio", project.masterTempoRatio, 0.85f..1.18f, "${"%.2f".format(project.masterTempoRatio)}x", StudioEmerald) {
                            onUpdateProjectMaster(project.copy(masterTempoRatio = it))
                        }
                        DawSlider("Master Pitch Shift", project.masterPitchSemitones, -6f..6f, "${"%.1f".format(project.masterPitchSemitones)} st", StudioCyan) {
                            onUpdateProjectMaster(project.copy(masterPitchSemitones = it))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Brickwall Limiter (${"%.1f".format(project.masterLimiterCeilingDb)} dB)", style = MaterialTheme.typography.bodySmall)
                            Switch(
                                checked = project.masterLimiterEnabled,
                                onCheckedChange = { onUpdateProjectMaster(project.copy(masterLimiterEnabled = it)) },
                            )
                        }
                    }
                }

                // Add Track Strip
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TrackType.entries.forEach { tt ->
                            OutlinedButton(onClick = { onAddTrack(tt) }) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(tt.label)
                            }
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                }
            }
        }
    }

    // Track FX Rack Modal Sheet
    fxSheetTrack?.let { current ->
        var vol by remember(current.id) { mutableFloatStateOf(current.volume) }
        var pan by remember(current.id) { mutableFloatStateOf(current.pan) }
        var eqLow by remember(current.id) { mutableFloatStateOf(current.eqLowDb) }
        var eqMid by remember(current.id) { mutableFloatStateOf(current.eqMidDb) }
        var eqHigh by remember(current.id) { mutableFloatStateOf(current.eqHighDb) }
        var compEnabled by remember(current.id) { mutableStateOf(current.compEnabled) }
        var compThresh by remember(current.id) { mutableFloatStateOf(current.compThresholdDb) }
        var reverb by remember(current.id) { mutableFloatStateOf(current.reverbMix) }
        var delayMix by remember(current.id) { mutableFloatStateOf(current.delayMix) }
        var delayMs by remember(current.id) { mutableFloatStateOf(current.delayMs) }
        var bassEnhance by remember(current.id) { mutableFloatStateOf(current.bassEnhance) }
        var chorusMix by remember(current.id) { mutableFloatStateOf(current.chorusMix) }
        var saturation by remember(current.id) { mutableFloatStateOf(current.saturationDrive) }
        var stereoWidth by remember(current.id) { mutableFloatStateOf(current.stereoWidth) }
        var noiseGateDb by remember(current.id) { mutableFloatStateOf(current.noiseGateDb) }

        ModalBottomSheet(
            onDismissRequest = { fxSheetTrack = null },
            containerColor = StudioRack,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text("${current.name} • V3 DSP FX Rack", style = MaterialTheme.typography.titleLarge, color = Color(current.colorHex))
                DawSlider("Volume", vol, 0f..1.4f, "${(vol * 100).toInt()}%", StudioAmber) { vol = it }
                DawSlider("Stereo Pan", pan, -1f..1f, if (pan < -0.05f) "L ${(-pan * 100).toInt()}" else if (pan > 0.05f) "R ${(pan * 100).toInt()}" else "Center", StudioCyan) { pan = it }
                Text("3-Band Biquad EQ", style = MaterialTheme.typography.titleSmall, color = StudioEmerald)
                DawSlider("Low Shelf (120 Hz)", eqLow, -12f..12f, "${"%.1f".format(eqLow)} dB", StudioEmerald) { eqLow = it }
                DawSlider("Mid Peak (1.2 kHz)", eqMid, -12f..12f, "${"%.1f".format(eqMid)} dB", StudioEmerald) { eqMid = it }
                DawSlider("High Shelf (6.5 kHz)", eqHigh, -12f..12f, "${"%.1f".format(eqHigh)} dB", StudioEmerald) { eqHigh = it }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Dynamics Compressor", style = MaterialTheme.typography.titleSmall)
                    Switch(checked = compEnabled, onCheckedChange = { compEnabled = it })
                }
                if (compEnabled) {
                    DawSlider("Threshold", compThresh, -32f..0f, "${"%.1f".format(compThresh)} dB", StudioAmber) { compThresh = it }
                }
                DawSlider("Bass Enhancer", bassEnhance, 0f..1f, "${(bassEnhance * 100).toInt()}%", StudioAmber) { bassEnhance = it }
                DawSlider("Saturation Drive", saturation, 0f..1f, "${(saturation * 100).toInt()}%", StudioCoral) { saturation = it }
                DawSlider("Stereo Chorus", chorusMix, 0f..0.8f, "${(chorusMix * 100).toInt()}%", StudioCyan) { chorusMix = it }
                DawSlider("Noise Gate", noiseGateDb, -72f..-18f, if (noiseGateDb <= -68f) "Off" else "${noiseGateDb.toInt()} dB", StudioEmerald) { noiseGateDb = it }
                DawSlider("Stereo Width (M/S)", stereoWidth, 0f..2f, "${(stereoWidth * 100).toInt()}%", StudioAmber) { stereoWidth = it }
                DawSlider("Schroeder Reverb Wet", reverb, 0f..0.8f, "${(reverb * 100).toInt()}%", StudioCyan) { reverb = it }
                DawSlider("Ping-Pong Delay Wet", delayMix, 0f..0.75f, "${(delayMix * 100).toInt()}%", StudioCyan) { delayMix = it }
                if (delayMix > 0.02f) {
                    DawSlider("Delay Time", delayMs, 80f..800f, "${delayMs.toInt()} ms", StudioAmber) { delayMs = it }
                }
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = {
                        onUpdateTrack(
                            current.copy(
                                volume = vol,
                                pan = pan,
                                eqLowDb = eqLow,
                                eqMidDb = eqMid,
                                eqHighDb = eqHigh,
                                compEnabled = compEnabled,
                                compThresholdDb = compThresh,
                                reverbMix = reverb,
                                delayMix = delayMix,
                                delayMs = delayMs,
                                bassEnhance = bassEnhance,
                                chorusMix = chorusMix,
                                saturationDrive = saturation,
                                stereoWidth = stereoWidth,
                                noiseGateDb = noiseGateDb,
                            ),
                            true,
                        )
                        fxSheetTrack = null
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = StudioAmber, contentColor = StudioObsidian),
                ) {
                    Text("Apply FX Settings", fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    // Subscription-Free Export Modal Sheet
    if (showExportSheet) {
        var fmt by remember { mutableStateOf(ExportFormat.WAV_16) }
        var target by remember { mutableStateOf(ExportTarget.FULL_MIX) }
        var sampleRate by remember { mutableIntStateOf(44100) }
        var bitrateKbps by remember { mutableIntStateOf(256) }

        ModalBottomSheet(
            onDismissRequest = { showExportSheet = false },
            containerColor = StudioRack,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Export Master & Stems", style = MaterialTheme.typography.headlineMedium, color = StudioAmber)
                Text(
                    "100% subscription-free local rendering. Zero watermarks or export paywalls.",
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioEmerald,
                )

                Text("Format", style = MaterialTheme.typography.titleSmall)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ExportFormat.entries.forEach { option ->
                        val sel = fmt == option
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = if (sel) StudioAmber.copy(alpha = 0.16f) else StudioModule,
                            border = BorderStroke(1.dp, if (sel) StudioAmber else StudioHairline),
                            onClick = { fmt = option },
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(option.label, style = MaterialTheme.typography.titleSmall, color = if (sel) StudioAmber else Color.White)
                                Text(option.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                Text("Stem / Output Target", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ExportTarget.entries.forEach { t ->
                        FilterChip(
                            selected = target == t,
                            onClick = { target = t },
                            label = { Text(t.label) },
                        )
                    }
                }

                Text("Sample Rate", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(44100, 48000).forEach { sr ->
                        FilterChip(
                            selected = sampleRate == sr,
                            onClick = { sampleRate = sr },
                            label = { Text("${sr / 1000.0} kHz", fontFamily = MonoFontFamily) },
                        )
                    }
                }

                if (fmt == ExportFormat.M4A_AAC) {
                    Text("AAC Bitrate", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(128, 192, 256, 320).forEach { br ->
                            FilterChip(
                                selected = bitrateKbps == br,
                                onClick = { bitrateKbps = br },
                                label = { Text("${br}k", fontFamily = MonoFontFamily) },
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        onExport(fmt, target, sampleRate, bitrateKbps)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("export_render_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = StudioEmerald, contentColor = StudioObsidian),
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Render & Save Locally", fontWeight = FontWeight.Bold)
                }

                if (lastExportResult != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = StudioEmerald.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, StudioEmerald.copy(alpha = 0.45f)),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Latest Render: ${lastExportResult.fileName}", style = MaterialTheme.typography.titleSmall, color = StudioEmerald)
                            Text(
                                "${lastExportResult.fileSizeBytes / 1024} KB • ${formatTimeMs(lastExportResult.durationMs)} • Peak ${"%.1f".format(lastExportResult.peakAfterLimitDb)} dBFS",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            )
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = {
                                    val share = onBuildShareIntent(lastExportResult.filePath, lastExportResult.format.mimeType)
                                    context.startActivity(Intent.createChooser(share, "Share ${lastExportResult.fileName}"))
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Share Exported Audio")
                            }
                        }
                    }
                }

                Text(
                    "Note on MP3: Android omits a built-in MP3 encoder. GOAT Studio provides true lossless WAV (16/24-bit), spec-valid lossless FLAC, and hardware AAC/M4A without fake file conversions.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(22.dp))
            }
        }
    }
}

@Composable
private fun ToggleBadge(
    text: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(6.dp),
        color = if (active) activeColor else StudioRack,
        border = BorderStroke(1.dp, if (active) activeColor else StudioBevel),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                color = if (active) StudioObsidian else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DawSlider(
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
