package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.GoatStrings
import com.example.data.local.ExportHistoryEntity
import com.example.data.local.ProjectEntity
import com.example.domain.StudioDestination
import com.example.ui.components.SectionHeader
import com.example.ui.components.StudioRackCard
import com.example.ui.components.formatTimeMs
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCoral
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioHairline
import com.example.ui.theme.StudioModule
import com.example.ui.theme.StudioObsidian

@Composable
fun ProjectsScreen(
    strings: GoatStrings,
    projects: List<ProjectEntity>,
    activeProjectId: Long?,
    exports: List<ExportHistoryEntity>,
    onOpenProject: (Long, StudioDestination) -> Unit,
    onRenameProject: (Long, String) -> Unit,
    onDuplicateProject: (Long) -> Unit,
    onDeleteProject: (Long) -> Unit,
    onNewProject: () -> Unit,
    onBuildShareIntent: (String, String) -> Intent,
) {
    val context = LocalContext.current
    var renamingProject by remember { mutableStateOf<ProjectEntity?>(null) }
    var renameText by remember { mutableStateOf("") }

    renamingProject?.let { target ->
        AlertDialog(
            onDismissRequest = { renamingProject = null },
            title = { Text(strings.rename) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("project_rename_input"),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRenameProject(target.id, renameText)
                        renamingProject = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StudioAmber, contentColor = StudioObsidian),
                ) { Text(strings.save, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { renamingProject = null }) { Text(strings.cancel) }
            },
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            SectionHeader(
                title = strings.navProjects,
                subtitle = "100% local Room storage • Your masters stay on device",
                icon = Icons.Rounded.FolderOpen,
                accent = StudioAmber,
                trailing = {
                    Button(
                        onClick = onNewProject,
                        modifier = Modifier.testTag("projects_new_button"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = StudioAmber, contentColor = StudioObsidian),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New", fontWeight = FontWeight.Bold)
                    }
                },
            )
        }

        if (projects.isEmpty()) {
            item {
                StudioRackCard {
                    Image(
                        painter = painterResource(R.drawable.img_empty_studio),
                        contentDescription = "Empty studio workstation",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(RoundedCornerShape(12.dp)),
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(strings.homeEmptyTitle, style = MaterialTheme.typography.titleMedium)
                    Text(
                        strings.homeEmptySub,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            items(projects, key = { it.id }) { proj ->
                val isActive = proj.id == activeProjectId
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = StudioModule,
                    border = BorderStroke(1.dp, if (isActive) StudioAmber.copy(alpha = 0.6f) else StudioHairline),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background((if (isActive) StudioAmber else StudioCyan).copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Rounded.GraphicEq,
                                    contentDescription = null,
                                    tint = if (isActive) StudioAmber else StudioCyan,
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(proj.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${proj.genre} • ${"%.1f".format(proj.bpm)} BPM • ${proj.musicalKey} ${proj.scale}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(
                                onClick = {
                                    renamingProject = proj
                                    renameText = proj.name
                                },
                                modifier = Modifier.testTag("project_rename_${proj.id}"),
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = strings.rename, tint = StudioCyan, modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = { onDuplicateProject(proj.id) },
                                modifier = Modifier.testTag("project_duplicate_${proj.id}"),
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = strings.duplicate, tint = StudioAmber, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onDeleteProject(proj.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = strings.delete, tint = StudioCoral, modifier = Modifier.size(18.dp))
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onOpenProject(proj.id, StudioDestination.DAW) },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = StudioAmber, contentColor = StudioObsidian),
                            ) {
                                Text(strings.homeOpenDaw, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onOpenProject(proj.id, StudioDestination.ANALYZER) },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(strings.navBeatAnalyzer, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        if (exports.isNotEmpty()) {
            item {
                Spacer(Modifier.height(8.dp))
                SectionHeader(
                    title = "Export History",
                    subtitle = "${exports.size} rendered audio file(s)",
                    accent = StudioEmerald,
                )
            }
            items(exports, key = { it.id }) { exp ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = StudioModule,
                    border = BorderStroke(1.dp, StudioHairline),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(exp.fileName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${exp.formatLabel} • ${exp.targetLabel} • ${exp.fileSizeBytes / 1024} KB • ${formatTimeMs(exp.durationMs)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = StudioEmerald,
                            )
                        }
                        IconButton(
                            onClick = {
                                val mime = when {
                                    exp.fileName.endsWith(".flac") -> "audio/flac"
                                    exp.fileName.endsWith(".m4a") -> "audio/mp4"
                                    else -> "audio/wav"
                                }
                                val intent = onBuildShareIntent(exp.filePath, mime)
                                context.startActivity(Intent.createChooser(intent, "Share ${exp.fileName}"))
                            }
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = "Share exported file", tint = StudioCyan)
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
