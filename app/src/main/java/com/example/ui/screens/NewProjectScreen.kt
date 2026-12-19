package com.example.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.RightsDeclaration
import com.example.ui.components.RightsDisclosureCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StudioRackCard
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioHairline
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioRack

@Composable
fun NewProjectScreen(
    onCreateProject: (
        name: String,
        genre: String,
        bpm: Float,
        musicalKey: String,
        scale: String,
        rights: RightsDeclaration,
        beatUri: Uri?,
        includeReferenceAudio: Boolean,
    ) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var genre by remember { mutableStateOf("Melodic R&B / Pop") }
    var bpm by remember { mutableFloatStateOf(124f) }
    var selectedKey by remember { mutableStateOf("A") }
    var selectedScale by remember { mutableStateOf("Minor") }
    var rights by remember { mutableStateOf(RightsDeclaration.OWN_ORIGINAL) }
    var selectedBeatUri by remember { mutableStateOf<Uri?>(null) }
    var includeReference by remember { mutableStateOf(true) }

    val keys = remember { listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B") }
    val genres = remember { listOf("Hip-Hop / Trap", "Melodic R&B / Pop", "Electronic / Dance", "Afrobeats", "Rock / Indie", "Boom Bap") }

    val beatPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            selectedBeatUri = uri
            includeReference = false
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            SectionHeader(
                title = "New Studio Session",
                subtitle = "Non-destructive local workspace • Zero paywalls",
                icon = Icons.Rounded.CreateNewFolder,
                accent = StudioAmber,
            )
        }

        item {
            StudioRackCard {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Project Name") },
                    placeholder = { Text("e.g. Midnight Skyline") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_project_name_input"),
                )
                Spacer(Modifier.height(14.dp))
                Text("Genre", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    genres.forEach { g ->
                        FilterChip(
                            selected = genre == g,
                            onClick = { genre = g },
                            label = { Text(g) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = StudioAmber.copy(alpha = 0.22f),
                                selectedLabelColor = StudioAmber,
                            ),
                        )
                    }
                }
            }
        }

        item {
            StudioRackCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Target Tempo", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "${bpm.toInt()} BPM",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                        color = StudioAmber,
                    )
                }
                Slider(
                    value = bpm,
                    onValueChange = { bpm = it },
                    valueRange = 64f..180f,
                    colors = SliderDefaults.colors(
                        thumbColor = StudioAmber,
                        activeTrackColor = StudioAmber,
                    ),
                )
                Spacer(Modifier.height(8.dp))
                Text("Musical Key & Scale", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    keys.forEach { k ->
                        FilterChip(
                            selected = selectedKey == k,
                            onClick = { selectedKey = k },
                            label = { Text(k, fontFamily = MonoFontFamily) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = StudioCyan.copy(alpha = 0.22f),
                                selectedLabelColor = StudioCyan,
                            ),
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Minor", "Major").forEach { sc ->
                        FilterChip(
                            selected = selectedScale == sc,
                            onClick = { selectedScale = sc },
                            label = { Text(sc) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = StudioEmerald.copy(alpha = 0.2f),
                                selectedLabelColor = StudioEmerald,
                            ),
                        )
                    }
                }
            }
        }

        item {
            StudioRackCard {
                Text("Universal Beat Import", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Supports MP3, WAV, FLAC, AAC, M4A, and OGG via Android Storage Picker.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        beatPicker.launch(arrayOf("audio/*", "application/ogg"))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("new_project_import_beat_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, if (selectedBeatUri != null) StudioEmerald else StudioCyan),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (selectedBeatUri != null) StudioEmerald else StudioCyan,
                    ),
                ) {
                    Icon(
                        imageVector = if (selectedBeatUri != null) Icons.Rounded.CheckCircle else Icons.Rounded.AudioFile,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (selectedBeatUri != null) "Beat Selected (Ready to Decode)" else "Select Beat File",
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                if (selectedBeatUri == null) {
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Include playable reference audio", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Generates synthesized beat + misaligned vocal guide for immediate testing.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = includeReference,
                            onCheckedChange = { includeReference = it },
                        )
                    }
                }
            }
        }

        item {
            StudioRackCard {
                Text("Rights & Usage Declaration", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    RightsDeclaration.entries.forEach { option ->
                        val selected = rights == option
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) StudioAmber.copy(alpha = 0.14f) else StudioRack,
                            border = BorderStroke(1.dp, if (selected) StudioAmber else StudioHairline),
                            onClick = { rights = option },
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    option.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (selected) StudioAmber else MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    option.summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        item { RightsDisclosureCard() }

        item {
            Button(
                onClick = {
                    onCreateProject(
                        name.ifBlank { "GOAT Session ${bpm.toInt()}" },
                        genre,
                        bpm,
                        selectedKey,
                        selectedScale,
                        rights,
                        selectedBeatUri,
                        includeReference && selectedBeatUri == null,
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("create_project_submit_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = StudioAmber,
                    contentColor = StudioObsidian,
                ),
            ) {
                Text("Create Session", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}
