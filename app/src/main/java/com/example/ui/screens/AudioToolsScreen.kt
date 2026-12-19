package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.StemSeparationCatalogue
import com.example.audio.ConvertedAudioResult
import com.example.audio.SeparatedStemsResult
import com.example.core.AppLanguage
import com.example.core.GoatStrings
import com.example.domain.ExportFormat
import com.example.domain.TrackType
import com.example.ui.components.SectionHeader
import com.example.ui.components.StudioRackCard
import com.example.ui.components.formatTimeMs
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioHairline
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioRack
import com.example.ui.theme.StudioViolet
import java.io.File

@Composable
fun AudioToolsScreen(
    strings: GoatStrings,
    hasActiveProject: Boolean,
    lastStems: SeparatedStemsResult?,
    convertedResults: List<ConvertedAudioResult>,
    onSeparateFromUri: (Uri) -> Unit,
    onSeparateActiveBeat: () -> Unit,
    onAddStemToDaw: (File, String, TrackType) -> Unit,
    onBatchConvert: (List<Uri>, ExportFormat, Int, Boolean) -> Unit,
    onBuildShareIntent: (String, String) -> Intent,
    onPreviewStemFile: (String) -> Unit = {},
) {
    val isTr = strings.lang == AppLanguage.TR
    var selectedStemModelId by remember { mutableStateOf("local_dsp_4stem") }
    var showAll40Taxonomy by remember { mutableStateOf(false) }
    val selectedStemModel = remember(selectedStemModelId) {
        StemSeparationCatalogue.models.firstOrNull { it.id == selectedStemModelId } ?: StemSeparationCatalogue.models.first()
    }
    val context = LocalContext.current
    var targetFormat by remember { mutableStateOf(ExportFormat.WAV_16) }
    var targetSampleRate by remember { mutableIntStateOf(44100) }
    var convertMono by remember { mutableStateOf(false) }

    val stemPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onSeparateFromUri(uri)
    }

    val batchPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) onBatchConvert(uris, targetFormat, targetSampleRate, convertMono)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            SectionHeader(
                title = strings.toolsTitle,
                subtitle = strings.toolsSubtitle,
                icon = Icons.Rounded.Build,
                accent = StudioCyan,
            )
        }

        // Stem Separator
        item {
            StudioRackCard(borderColor = StudioViolet.copy(alpha = 0.45f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.CallSplit, contentDescription = null, tint = StudioViolet, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.toolsSepTitle, style = MaterialTheme.typography.titleMedium, color = StudioViolet)
                }
                Spacer(Modifier.height(6.dp))
                Text(strings.toolsSepSub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                // Capability-aware Model Selector (40-Stem Architecture)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    StemSeparationCatalogue.models.forEach { m ->
                        FilterChip(
                            selected = selectedStemModelId == m.id,
                            onClick = { selectedStemModelId = m.id },
                            label = { Text("${m.name} (${m.supportedStemIds.size})") },
                            modifier = Modifier.testTag("stem_model_${m.id}"),
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = StudioRack,
                    border = BorderStroke(1.dp, if (selectedStemModel.isAvailableLocally) StudioEmerald.copy(alpha = 0.45f) else StudioAmber.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            "${selectedStemModel.architecture} • ${selectedStemModel.supportedStemIds.size}/40 stems • ${selectedStemModel.license}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            color = if (selectedStemModel.isAvailableLocally) StudioEmerald else StudioAmber,
                        )
                        Text(
                            if (isTr) selectedStemModel.notesTr else selectedStemModel.notesEn,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(4.dp))
                        OutlinedButton(
                            onClick = { showAll40Taxonomy = !showAll40Taxonomy },
                            modifier = Modifier.height(36.dp).testTag("toggle_40_stem_matrix"),
                        ) {
                            Text(if (showAll40Taxonomy) (if (isTr) "40 Kategoriyi Gizle" else "Hide 40 Categories") else (if (isTr) "40 Stem Kategorisini Göster" else "Show 40-Stem Matrix"), fontSize = 11.sp)
                        }
                        if (showAll40Taxonomy) {
                            Spacer(Modifier.height(6.dp))
                            val grouped = StemSeparationCatalogue.all40Stems.groupBy { it.group }
                            grouped.forEach { (grp, list) ->
                                Text("$grp:", style = MaterialTheme.typography.labelSmall, color = StudioCyan, fontWeight = FontWeight.Bold)
                                Text(
                                    list.joinToString(" • ") { s ->
                                        val ok = s.id in selectedStemModel.supportedStemIds
                                        val lbl = if (isTr) s.labelTr else s.labelEn
                                        if (ok) "✓ $lbl" else "○ $lbl"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { stemPicker.launch(arrayOf("audio/*", "application/ogg")) },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("tools_sep_pick_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = StudioViolet, contentColor = MaterialTheme.colorScheme.onBackground),
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.toolsSepButton, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onSeparateActiveBeat,
                        enabled = hasActiveProject,
                        modifier = Modifier.height(48.dp).testTag("tools_sep_active_button"),
                    ) {
                        Text("Active Beat")
                    }
                }

                if (lastStems != null) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "${lastStems.sourceName} • ${formatTimeMs(lastStems.durationMs)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = StudioEmerald,
                    )
                    Spacer(Modifier.height(6.dp))
                    val items = listOf(
                        Triple("Vocals", lastStems.vocalsFile, TrackType.VOCAL_LEAD),
                        Triple("Instrumental", lastStems.instrumentalFile, TrackType.BEAT),
                        Triple("Bass", lastStems.bassFile, TrackType.BASS),
                        Triple("Drums", lastStems.drumsFile, TrackType.DRUMS),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items.forEach { (label, file, type) ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                color = StudioRack,
                                border = BorderStroke(1.dp, StudioHairline),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(label, style = MaterialTheme.typography.titleSmall)
                                        Text("${file.length() / 1024} KB • WAV", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = { onPreviewStemFile(file.absolutePath) }) {
                                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Preview $label stem", tint = StudioEmerald, modifier = Modifier.size(20.dp))
                                        }
                                        OutlinedButton(onClick = { onAddStemToDaw(file, "${lastStems.sourceName.take(16)} [$label]", type) }) {
                                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(strings.toolsAddToDaw)
                                        }
                                        IconButton(onClick = {
                                            val intent = onBuildShareIntent(file.absolutePath, "audio/wav")
                                            context.startActivity(Intent.createChooser(intent, "Share $label stem"))
                                        }) {
                                            Icon(Icons.Rounded.Share, contentDescription = strings.share, tint = StudioCyan, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Batch Audio Format Converter
        item {
            StudioRackCard(borderColor = StudioAmber.copy(alpha = 0.4f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.toolsConvTitle, style = MaterialTheme.typography.titleMedium, color = StudioAmber)
                }
                Spacer(Modifier.height(4.dp))
                Text(strings.toolsConvSub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = StudioRack,
                    border = BorderStroke(1.dp, StudioAmber.copy(alpha = 0.3f)),
                ) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Rounded.Info, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.toolsConvDisclosure, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(ExportFormat.WAV_16, ExportFormat.WAV_24, ExportFormat.FLAC).forEach { fmt ->
                        FilterChip(
                            selected = targetFormat == fmt,
                            onClick = { targetFormat = fmt },
                            label = { Text(fmt.label) },
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    listOf(44100, 48000).forEach { sr ->
                        FilterChip(
                            selected = targetSampleRate == sr,
                            onClick = { targetSampleRate = sr },
                            label = { Text("${sr / 1000.0} kHz", fontFamily = MonoFontFamily) },
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Text("Mono", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = convertMono, onCheckedChange = { convertMono = it })
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { batchPicker.launch(arrayOf("audio/*", "application/ogg")) },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("tools_batch_convert_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = StudioAmber, contentColor = StudioObsidian),
                ) {
                    Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.toolsConvRunBatch, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (convertedResults.isNotEmpty()) {
            items(convertedResults, key = { it.outputFile.absolutePath }) { conv ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = StudioRack,
                    border = BorderStroke(1.dp, StudioEmerald.copy(alpha = 0.35f)),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(conv.outputFile.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${conv.formatLabel} • ${conv.sampleRate / 1000.0} kHz • ${if (conv.channels == 1) "Mono" else "Stereo"} • ${conv.fileSizeBytes / 1024} KB",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = StudioEmerald,
                            )
                        }
                        IconButton(onClick = {
                            val mime = if (conv.outputFile.extension == "flac") "audio/flac" else "audio/wav"
                            val intent = onBuildShareIntent(conv.outputFile.absolutePath, mime)
                            context.startActivity(Intent.createChooser(intent, "Share ${conv.outputFile.name}"))
                        }) {
                            Icon(Icons.Rounded.Share, contentDescription = strings.share, tint = StudioCyan)
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
