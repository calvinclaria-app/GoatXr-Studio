package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLink
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.GoatStrings
import com.example.data.local.ExternalReferenceEntity
import com.example.ui.components.SectionHeader
import com.example.ui.components.StudioRackCard
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCoral
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioHairline
import com.example.ui.theme.StudioObsidian

@Composable
fun ExternalReferencesScreen(
    strings: GoatStrings,
    references: List<ExternalReferenceEntity>,
    onAddReference: (platform: String, title: String, artist: String, url: String, notes: String) -> Unit,
    onDeleteReference: (ExternalReferenceEntity) -> Unit,
    onImportAuthorizedLocalAudio: (Uri) -> Unit,
) {
    val isTr = strings.lang == AppLanguage.TR
    val context = LocalContext.current

    var platform by remember { mutableStateOf("YOUTUBE") }
    var title by remember { mutableStateOf("") }
    var artist by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    val localAudioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportAuthorizedLocalAudio(uri)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            SectionHeader(
                title = if (isTr) "Harici Şarkı Referansları" else "External Song References",
                subtitle = if (isTr)
                    "YouTube & Spotify yalnızca metadata/bağlantı referansı — akış indirme yapılmaz"
                else
                    "YouTube & Spotify metadata/link references only — zero stream ripping",
                icon = Icons.Rounded.Link,
                accent = StudioAmber,
            )
        }

        // Strict Compliance Card
        item {
            StudioRackCard(borderColor = StudioCoral.copy(alpha = 0.45f)) {
                Text(
                    if (isTr)
                        "Yasal & DRM İlkesi: YouTube veya Spotify'dan izinsiz ses indirme, stream ripping, DRM atlatma veya çevrimdışı kopyalama kesinlikle yapılmaz. Platform linkleri yerel ses dosyalarından ayrı saklanır. DAW düzenlemesi için kendi yetkili yerel dosyanızı aktarın."
                    else
                        "Legal & DRM Policy: No YouTube/Spotify downloading, stream ripping, DRM circumvention, or unauthorized offline extraction. External metadata & links remain strictly separate from local DAW audio files.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { localAudioPicker.launch(arrayOf("audio/*", "application/ogg")) },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("ext_ref_import_local_audio"),
                ) {
                    Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isTr) "Kendi Yetkili Yerel Ses Dosyanı Aktar" else "Import Your Own Local Audio File")
                }
            }
        }

        // Add Reference Form
        item {
            StudioRackCard {
                Text(
                    if (isTr) "Referans Bağlantı Ekle" else "Add Reference Link",
                    style = MaterialTheme.typography.titleMedium,
                    color = StudioCyan,
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("YOUTUBE", "SPOTIFY", "OTHER").forEach { p ->
                        FilterChip(
                            selected = platform == p,
                            onClick = { platform = p },
                            label = { Text(p) },
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (isTr) "Şarkı / Referans Başlığı" else "Song / Reference Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("ext_ref_title_input"),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = artist,
                    onValueChange = { artist = it },
                    label = { Text(if (isTr) "Sanatçı / Prodüktör (İsteğe Bağlı)" else "Artist / Producer (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("Official URL (https://...)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("ext_ref_url_input"),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(if (isTr) "Tempo / Düzenleme Notları" else "Tempo / Arrangement Notes") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        onAddReference(platform, title, artist, url, notes)
                        if (title.isNotBlank() && url.isNotBlank()) {
                            title = ""; artist = ""; url = ""; notes = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("ext_ref_add_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = StudioAmber, contentColor = StudioObsidian),
                ) {
                    Icon(Icons.Rounded.AddLink, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isTr) "Referans Olarak Kaydet" else "Save Reference Link", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Saved References List
        item {
            Text(
                if (isTr) "Kayıtlı Referanslar (${references.size})" else "Saved References (${references.size})",
                style = MaterialTheme.typography.titleMedium,
            )
        }
        items(references, key = { it.id }) { ref ->
            val accent = when (ref.platform) {
                "YOUTUBE" -> StudioCoral
                "SPOTIFY" -> StudioEmerald
                else -> StudioCyan
            }
            StudioRackCard(borderColor = accent.copy(alpha = 0.4f)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = accent.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                            ) {
                                Text(ref.platform, style = MaterialTheme.typography.labelSmall, color = accent, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(ref.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        if (ref.artist.isNotBlank()) {
                            Text(ref.artist, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(ref.url, style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = StudioCyan)
                        if (ref.notes.isNotBlank()) {
                            Text(ref.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    IconButton(onClick = { onDeleteReference(ref) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = strings.delete, tint = StudioCoral)
                    }
                }
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = {
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(ref.url))) }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isTr) "Resmi Uygulamada / Tarayıcıda Aç" else "Open in Official App / Browser")
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
