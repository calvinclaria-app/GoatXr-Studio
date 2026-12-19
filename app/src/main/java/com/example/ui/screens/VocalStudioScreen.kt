package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.ai.SunoPromptBridge
import com.example.data.local.ClipEntity
import com.example.data.local.ProjectEntity
import com.example.domain.AiProviderType
import com.example.domain.AiTaskState
import com.example.domain.AlignmentReport
import com.example.domain.StudioDestination
import com.example.domain.TrackType
import com.example.domain.VocalBlueprint
import com.example.domain.VocalDeliveryStyle
import com.example.domain.VocalVoiceMode
import com.example.ui.components.MetricPill
import com.example.ui.components.StudioRackCard
import com.example.ui.components.formatTimeMs
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCoral
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioHairline
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioRack
import com.example.ui.theme.StudioViolet
import kotlin.math.abs

@Composable
fun VocalStudioScreen(
    activeProject: ProjectEntity?,
    vocalClips: List<ClipEntity>,
    alignmentReport: AlignmentReport?,
    aiBlueprintState: AiTaskState<VocalBlueprint>,
    activeProvider: AiProviderType,
    isRecording: Boolean,
    recordingLevel: Float,
    recordingElapsedMs: Long,
    onStartRecord: () -> Unit,
    onStopRecord: () -> Unit,
    onImportVocal: (Uri, TrackType) -> Unit,
    onRunAutoAlign: (clipId: Long?, pitchSemitones: Float, manualShiftMs: Long, tempoLock: Boolean) -> Unit,
    onRestoreOriginal: (Long) -> Unit,
    onCreateDoubleTrack: (Long) -> Unit,
    onGenerateBlueprint: (
        concept: String,
        genre: String,
        voiceMode: VocalVoiceMode,
        delivery: VocalDeliveryStyle,
        harmonies: Boolean,
        doubles: Boolean,
        adlibs: Boolean,
    ) -> Unit,
    onNavigate: (StudioDestination) -> Unit,
) {
    val context = LocalContext.current
    var micDenied by remember { mutableStateOf(false) }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        micDenied = !granted
        if (granted) onStartRecord()
    }

    val vocalPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportVocal(uri, TrackType.VOCAL_LEAD)
    }

    // Alignment controls state
    var pitchSemitones by remember { mutableFloatStateOf(0f) }
    var manualShiftMs by remember { mutableFloatStateOf(0f) }
    var preserveTempoLock by remember { mutableStateOf(true) }

    // AI Vocal Blueprint controls
    var concept by remember { mutableStateOf("") }
    var voiceMode by remember { mutableStateOf(VocalVoiceMode.FEMALE) }
    var delivery by remember { mutableStateOf(VocalDeliveryStyle.MELODIC_SINGING) }
    var enableHarmonies by remember { mutableStateOf(true) }
    var enableDoubles by remember { mutableStateOf(true) }
    var enableAdlibs by remember { mutableStateOf(true) }
    var copiedSunoPrompt by remember { mutableStateOf(false) }

    val primaryVocalClip = vocalClips.firstOrNull()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Booth Hero Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .clip(RoundedCornerShape(20.dp))
            ) {
                Image(
                    painter = painterResource(R.drawable.img_vocal_studio),
                    contentDescription = "Dark studio condenser vocal booth",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    StudioObsidian.copy(alpha = 0.94f),
                                    StudioObsidian.copy(alpha = 0.65f),
                                    StudioObsidian.copy(alpha = 0.2f),
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text("AI VOCAL STUDIO", style = MaterialTheme.typography.labelSmall, color = StudioCyan)
                    Spacer(Modifier.height(4.dp))
                    Text("Record, Sync & Layer", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Non-destructive alignment • Original takes stay intact",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Capture / Import Vocal Controls
        item {
            StudioRackCard {
                Text("1. Capture or Import Vocal Take", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = {
                            if (isRecording) {
                                onStopRecord()
                            } else {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    micDenied = false
                                    onStartRecord()
                                } else {
                                    micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("vocal_record_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isRecording) StudioCoral else StudioCyan,
                            contentColor = StudioObsidian,
                        ),
                    ) {
                        Icon(
                            imageVector = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (isRecording) "Stop" else "Record", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { vocalPicker.launch(arrayOf("audio/*", "application/ogg")) },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("vocal_import_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, StudioAmber.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = StudioAmber),
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Import Vocal", fontWeight = FontWeight.SemiBold)
                    }
                }
                if (isRecording) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("LIVE INPUT", style = MaterialTheme.typography.labelSmall, color = StudioCoral)
                        Text(
                            formatTimeMs(recordingElapsedMs),
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                            color = StudioCoral,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { recordingLevel.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = if (recordingLevel > 0.85f) StudioCoral else StudioEmerald,
                        trackColor = StudioRack,
                    )
                }
                if (micDenied) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Microphone permission denied. Grant it in Android Settings to record live vocals, or import a vocal file.",
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioCoral,
                    )
                }
                if (primaryVocalClip != null) {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = StudioRack,
                        border = BorderStroke(1.dp, StudioHairline),
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(primaryVocalClip.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${formatTimeMs(primaryVocalClip.sourceDurationMs)} • ${if (primaryVocalClip.isAlignedCopy) "Aligned Copy (Original Safe)" else "Original Unedited"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (primaryVocalClip.isAlignedCopy) StudioEmerald else StudioAmber,
                                )
                            }
                            if (primaryVocalClip.isAlignedCopy) {
                                OutlinedButton(
                                    onClick = { onRestoreOriginal(primaryVocalClip.id) },
                                    modifier = Modifier.testTag("vocal_restore_original_button"),
                                ) {
                                    Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Orig")
                                }
                            }
                        }
                    }
                }
            }
        }

        // ★ STAR FEATURE: Automatic Vocal-Beat Alignment Engine
        item {
            StudioRackCard(borderColor = StudioEmerald.copy(alpha = 0.4f)) {
                Text("2. Automatic Vocal-Beat Alignment", style = MaterialTheme.typography.titleMedium, color = StudioEmerald)
                Text(
                    "Matches vocal tempo & phrase transients onto the beat grid using WSOLA-lite time-stretching without overwriting your original recording.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Tempo-Lock Stretch (WSOLA-lite)", style = MaterialTheme.typography.titleSmall)
                    Switch(checked = preserveTempoLock, onCheckedChange = { preserveTempoLock = it })
                }

                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Pitch Shift", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "${if (pitchSemitones > 0) "+" else ""}${"%.1f".format(pitchSemitones)} st",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                        color = StudioCyan,
                    )
                }
                Slider(
                    value = pitchSemitones,
                    onValueChange = { pitchSemitones = it },
                    valueRange = -12f..12f,
                    colors = SliderDefaults.colors(thumbColor = StudioCyan, activeTrackColor = StudioCyan),
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Manual Pocket Offset", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "${if (manualShiftMs > 0) "+" else ""}${manualShiftMs.toInt()} ms",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                        color = StudioAmber,
                    )
                }
                Slider(
                    value = manualShiftMs,
                    onValueChange = { manualShiftMs = it },
                    valueRange = -200f..200f,
                    colors = SliderDefaults.colors(thumbColor = StudioAmber, activeTrackColor = StudioAmber),
                )

                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = {
                        onRunAutoAlign(primaryVocalClip?.id, pitchSemitones, manualShiftMs.toLong(), preserveTempoLock)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("run_auto_align_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StudioEmerald,
                        contentColor = StudioObsidian,
                    ),
                ) {
                    Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("AUTO-ALIGN VOCAL TO BEAT", fontWeight = FontWeight.Bold)
                }

                if (primaryVocalClip != null) {
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onCreateDoubleTrack(primaryVocalClip.id) },
                            modifier = Modifier.weight(1f).testTag("add_double_track_button"),
                        ) {
                            Icon(Icons.Rounded.Layers, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Double Track")
                        }
                        OutlinedButton(
                            onClick = { onNavigate(StudioDestination.DAW) },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Preview DAW")
                        }
                    }
                }
            }
        }

        // Before vs After Alignment Diagnostics
        if (alignmentReport != null) {
            item {
                StudioRackCard(borderColor = StudioCyan.copy(alpha = 0.4f)) {
                    Text("ALIGNMENT ACCURACY REPORT", style = MaterialTheme.typography.labelSmall, color = StudioCyan)
                    Spacer(Modifier.height(6.dp))
                    Text(alignmentReport.summary, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricPill("ERROR BEFORE", "${"%.1f".format(alignmentReport.avgErrorBeforeMs)} ms", StudioCoral, Modifier.weight(1f))
                        MetricPill("ERROR AFTER", "${"%.1f".format(alignmentReport.avgErrorAfterMs)} ms", StudioEmerald, Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricPill("STRETCH", "${"%.2f".format(alignmentReport.appliedStretchRatio)}x", StudioAmber, Modifier.weight(1f))
                        MetricPill("SHIFT", "${if (alignmentReport.appliedGlobalShiftMs >= 0) "+" else ""}${alignmentReport.appliedGlobalShiftMs} ms", StudioCyan, Modifier.weight(1f))
                    }

                    if (alignmentReport.phrases.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Text("Phrase Transient Offsets (Before → After)", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(6.dp))
                        alignmentReport.phrases.take(6).forEach { ph ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    "P${ph.phraseIndex}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.width(30.dp),
                                )
                                Text(
                                    "${"%.0f".format(abs(ph.offsetBeforeMs))} ms",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                    color = StudioCoral,
                                )
                                Text("→", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    "${"%.0f".format(abs(ph.offsetAfterMs))} ms",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                    color = StudioEmerald,
                                )
                            }
                        }
                    }
                }
            }
        }

        // AI Vocal Blueprint Studio (Gemini / OpenAI / Local)
        item {
            StudioRackCard(borderColor = StudioViolet.copy(alpha = 0.4f)) {
                Text("3. AI Vocal Blueprint & Lyrics", style = MaterialTheme.typography.titleMedium, color = StudioViolet)
                Text(
                    "Powered by ${activeProvider.label} • Melodic singing enforced when selected (never spoken-word).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = concept,
                    onValueChange = { concept = it },
                    label = { Text("Song Theme / Mood") },
                    placeholder = { Text("e.g. Driving through neon rain after heartbreak") },
                    modifier = Modifier.fillMaxWidth().testTag("vocal_concept_input"),
                )
                Spacer(Modifier.height(10.dp))
                Text("Voice Arrangement", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    VocalVoiceMode.entries.forEach { m ->
                        FilterChip(
                            selected = voiceMode == m,
                            onClick = { voiceMode = m },
                            label = { Text(m.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = StudioViolet.copy(alpha = 0.25f),
                                selectedLabelColor = StudioViolet,
                            ),
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("Delivery Style", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    VocalDeliveryStyle.entries.forEach { d ->
                        FilterChip(
                            selected = delivery == d,
                            onClick = { delivery = d },
                            label = { Text(d.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = StudioCyan.copy(alpha = 0.22f),
                                selectedLabelColor = StudioCyan,
                            ),
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FilterChip(selected = enableHarmonies, onClick = { enableHarmonies = !enableHarmonies }, label = { Text("Harmonies") })
                    FilterChip(selected = enableDoubles, onClick = { enableDoubles = !enableDoubles }, label = { Text("Doubles") })
                    FilterChip(selected = enableAdlibs, onClick = { enableAdlibs = !enableAdlibs }, label = { Text("Ad-Libs") })
                }
                Spacer(Modifier.height(10.dp))

                if (activeProvider == AiProviderType.SUNO_WORKFLOW) {
                    val promptText = SunoPromptBridge.buildAuthorizedExportPrompt(
                        concept = concept.ifBlank { "Neon midnight hook" },
                        genre = activeProject?.genre ?: "Pop / R&B",
                        bpm = activeProject?.bpm ?: 124f,
                        musicalKey = activeProject?.musicalKey ?: "A",
                        scale = activeProject?.scale ?: "Minor",
                        voiceMode = voiceMode,
                        delivery = delivery,
                    )
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = StudioRack,
                        border = BorderStroke(1.dp, StudioAmber.copy(alpha = 0.4f)),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("SUNO OFFICIAL MCP BRIDGE", style = MaterialTheme.typography.labelSmall, color = StudioAmber)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Connect an authorized Suno MCP token in AI Models (https://api.suno.com/mcp), or copy this formatted prompt into your Suno session and import the rendered stem back for alignment & mixing.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(promptText, style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily))
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("GOAT Studio Suno Prompt", promptText))
                                    copiedSunoPrompt = true
                                }
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (copiedSunoPrompt) "Copied Prompt!" else "Copy Suno Prompt")
                            }
                        }
                    }
                } else {
                    Button(
                        onClick = {
                            onGenerateBlueprint(
                                concept,
                                activeProject?.genre ?: "Melodic R&B / Pop",
                                voiceMode,
                                delivery,
                                enableHarmonies,
                                enableDoubles,
                                enableAdlibs,
                            )
                        },
                        enabled = aiBlueprintState !is AiTaskState.Loading && aiBlueprintState !is AiTaskState.Streaming,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("generate_vocal_blueprint_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StudioViolet,
                            contentColor = Color.White,
                        ),
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Generate Vocal Blueprint", fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(Modifier.height(10.dp))
                when (aiBlueprintState) {
                    is AiTaskState.Idle -> Unit
                    is AiTaskState.Loading -> Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = StudioViolet, strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(aiBlueprintState.status, style = MaterialTheme.typography.bodySmall, color = StudioViolet)
                    }
                    is AiTaskState.Streaming -> Text(aiBlueprintState.partialText, style = MaterialTheme.typography.bodySmall, color = StudioCyan)
                    is AiTaskState.Error -> Text(aiBlueprintState.message, style = MaterialTheme.typography.bodySmall, color = StudioCoral)
                    is AiTaskState.Success -> {
                        val bp = aiBlueprintState.data
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = StudioRack,
                            border = BorderStroke(1.dp, StudioViolet.copy(alpha = 0.45f)),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(bp.title, style = MaterialTheme.typography.titleMedium, color = StudioAmber)
                                Text("${bp.deliveryMode} • ${bp.voiceArrangement}", style = MaterialTheme.typography.labelSmall, color = StudioCyan)
                                if (bp.keyAndTempoGuide.isNotBlank()) {
                                    Text(bp.keyAndTempoGuide, style = MaterialTheme.typography.bodySmall)
                                }
                                Text("HARMONY & DOUBLE PLAN", style = MaterialTheme.typography.labelSmall, color = StudioEmerald)
                                Text(bp.harmonyAndDoublePlan, style = MaterialTheme.typography.bodySmall)
                                bp.sections.forEach { sec ->
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(8.dp),
                                        color = StudioObsidian,
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text(
                                                "${sec.sectionName} (${sec.bars}) • ${sec.targetPitchRange}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                                color = StudioAmber,
                                            )
                                            Text(sec.rhythmPocket, style = MaterialTheme.typography.labelSmall, color = StudioCyan)
                                            Spacer(Modifier.height(4.dp))
                                            Text(sec.lyrics, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                                Text("Generated via ${bp.providerUsed}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
