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
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Unarchive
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
import com.example.core.GoatStrings
import com.example.data.BackupExportResult
import com.example.data.BackupImportResult
import com.example.data.local.ExportHistoryEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.TrackEntity
import com.example.domain.ExportFormat
import com.example.domain.ExportResult
import com.example.domain.ExportTarget
import com.example.domain.NormalizationMode
import com.example.ui.components.SectionHeader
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

@Composable
fun ExportAndBackupScreen(
    strings: GoatStrings,
    activeProject: ProjectEntity?,
    tracks: List<TrackEntity>,
    exports: List<ExportHistoryEntity>,
    lastExport: ExportResult?,
    lastBackupExport: BackupExportResult?,
    lastBackupImport: BackupImportResult?,
    onExport: (ExportFormat, ExportTarget, Int, Int, Boolean, NormalizationMode, Long?) -> Unit,
    onExportZip: () -> Unit,
    onImportZip: (Uri) -> Unit,
    onBuildShareIntent: (String, String) -> Intent,
) {
    val context = LocalContext.current
    var format by remember { mutableStateOf(ExportFormat.WAV_16) }
    var target by remember { mutableStateOf(ExportTarget.FULL_MIX) }
    var selectedTrackId by remember { mutableStateOf<Long?>(null) }
    var sampleRate by remember { mutableIntStateOf(44100) }
    var bitrateKbps by remember { mutableIntStateOf(256) }
    var mono by remember { mutableStateOf(false) }
    var normalization by remember { mutableStateOf(NormalizationMode.PEAK_MINUS_1) }

    val zipPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImportZip(uri)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            SectionHeader(
                title = strings.expTitle,
                subtitle = strings.expSubtitle,
                icon = Icons.Rounded.Download,
                accent = StudioEmerald,
            )
        }

        // Single Unified Full Project ZIP Backup Card
        item {
            StudioRackCard(borderColor = StudioAmber.copy(alpha = 0.5f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.FolderZip, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.backupTitle, style = MaterialTheme.typography.titleMedium, color = StudioAmber)
                }
                Spacer(Modifier.height(4.dp))
                Text(strings.backupSub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = StudioRack,
                    border = BorderStroke(1.dp, StudioEmerald.copy(alpha = 0.3f)),
                ) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = StudioEmerald, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.backupSecurityNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onExportZip,
                        enabled = activeProject != null,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("backup_export_zip_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = StudioAmber, contentColor = StudioObsidian),
                    ) {
                        Icon(Icons.Rounded.Archive, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.backupExportBtn, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { zipPicker.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("backup_import_zip_button"),
                    ) {
                        Icon(Icons.Rounded.Unarchive, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.backupImportBtn, maxLines = 1)
                    }
                }

                if (lastBackupExport != null) {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = StudioEmerald.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, StudioEmerald.copy(alpha = 0.45f)),
                    ) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(lastBackupExport.zipFile.name, style = MaterialTheme.typography.titleSmall, color = StudioEmerald, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${lastBackupExport.fileSizeBytes / 1024} KB • ${lastBackupExport.trackCount} tracks • ${lastBackupExport.includedAudioCount} audio files",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                )
                            }
                            IconButton(onClick = {
                                val intent = onBuildShareIntent(lastBackupExport.zipFile.absolutePath, "application/zip")
                                context.startActivity(Intent.createChooser(intent, "Share Project ZIP Backup"))
                            }) {
                                Icon(Icons.Rounded.Share, contentDescription = strings.share, tint = StudioCyan)
                            }
                        }
                    }
                }

                if (lastBackupImport != null) {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = if (lastBackupImport.missingReferences.isEmpty()) StudioCyan.copy(alpha = 0.12f) else StudioCoral.copy(alpha = 0.12f),
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Restored: ${lastBackupImport.projectName}", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${lastBackupImport.restoredTracks} tracks • ${lastBackupImport.restoredClips} clips • Missing: ${lastBackupImport.missingReferences.size}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            )
                        }
                    }
                }
            }
        }

        // Audio Mix / Stem Render Card
        item {
            StudioRackCard(borderColor = StudioEmerald.copy(alpha = 0.4f)) {
                Text(strings.expFormat, style = MaterialTheme.typography.titleSmall, color = StudioEmerald)
                Spacer(Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ExportFormat.entries.forEach { option ->
                        val sel = format == option
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = if (sel) StudioEmerald.copy(alpha = 0.16f) else StudioRack,
                            border = BorderStroke(1.dp, if (sel) StudioEmerald else StudioHairline),
                            onClick = { format = option },
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(option.label, style = MaterialTheme.typography.titleSmall, color = if (sel) StudioEmerald else MaterialTheme.colorScheme.onSurface)
                                Text(option.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(strings.expTarget, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(4.dp))
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ExportTarget.entries.forEach { t ->
                        FilterChip(
                            selected = selectedTrackId == null && target == t,
                            onClick = {
                                selectedTrackId = null
                                target = t
                            },
                            label = { Text(t.label) },
                        )
                    }
                    tracks.forEach { tr ->
                        FilterChip(
                            selected = selectedTrackId == tr.id,
                            onClick = { selectedTrackId = tr.id },
                            label = { Text(tr.name) },
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(strings.expNormalization, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(4.dp))
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NormalizationMode.entries.forEach { mode ->
                        FilterChip(
                            selected = normalization == mode,
                            onClick = { normalization = mode },
                            label = { Text(mode.label) },
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    listOf(44100, 48000).forEach { sr ->
                        FilterChip(
                            selected = sampleRate == sr,
                            onClick = { sampleRate = sr },
                            label = { Text("${sr / 1000.0} kHz", fontFamily = MonoFontFamily) },
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Text(if (mono) "Mono" else "Stereo", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = mono, onCheckedChange = { mono = it })
                }
                if (format == ExportFormat.M4A_AAC) {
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
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { onExport(format, target, sampleRate, bitrateKbps, mono, normalization, selectedTrackId) },
                    enabled = activeProject != null,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("export_hub_render_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = StudioEmerald, contentColor = StudioObsidian),
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.expRenderBtn, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(8.dp))
                Text(strings.expMp3Note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                if (lastExport != null) {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = StudioEmerald.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, StudioEmerald.copy(alpha = 0.45f)),
                    ) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(lastExport.fileName, style = MaterialTheme.typography.titleSmall, color = StudioEmerald, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${lastExport.fileSizeBytes / 1024} KB • ${formatTimeMs(lastExport.durationMs)} • Peak ${"%.1f".format(lastExport.peakAfterLimitDb)} dBFS",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                )
                            }
                            IconButton(onClick = {
                                val intent = onBuildShareIntent(lastExport.filePath, lastExport.format.mimeType)
                                context.startActivity(Intent.createChooser(intent, "Share ${lastExport.fileName}"))
                            }) {
                                Icon(Icons.Rounded.Share, contentDescription = strings.share, tint = StudioCyan)
                            }
                        }
                    }
                }
            }
        }

        if (exports.isNotEmpty()) {
            item { Text("Export History (${exports.size})", style = MaterialTheme.typography.titleMedium) }
            items(exports.take(15), key = { it.id }) { exp ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = StudioRack,
                    border = BorderStroke(1.dp, StudioHairline),
                ) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(exp.fileName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${exp.formatLabel} • ${exp.targetLabel} • ${exp.fileSizeBytes / 1024} KB", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = StudioEmerald)
                        }
                        IconButton(onClick = {
                            val mime = when {
                                exp.fileName.endsWith(".flac") -> "audio/flac"
                                exp.fileName.endsWith(".m4a") -> "audio/mp4"
                                else -> "audio/wav"
                            }
                            val intent = onBuildShareIntent(exp.filePath, mime)
                            context.startActivity(Intent.createChooser(intent, "Share ${exp.fileName}"))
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
