package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AppLanguage
import com.example.core.GoatStrings
import com.example.ui.components.SectionHeader
import com.example.ui.components.StudioRackCard
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioHairline
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioRack

private const val REPO_URL = "https://github.com/calvinclaria-app/GoatXr-Studio"

@Composable
fun AboutOpenSourceScreen(strings: GoatStrings) {
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            SectionHeader(
                title = strings.aboutTitle,
                subtitle = strings.aboutSubtitle,
                icon = Icons.Rounded.Code,
                accent = StudioAmber,
            )
        }

        // App Header & GitHub Source Repository
        item {
            StudioRackCard(borderColor = StudioAmber.copy(alpha = 0.5f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(R.drawable.ic_goat_studio_fg),
                        contentDescription = "GOAT Studio icon",
                        modifier = Modifier.size(56.dp).clip(RoundedCornerShape(14.dp)),
                    )
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text("GOAT Studio V4.2", style = MaterialTheme.typography.titleLarge, color = StudioAmber)
                        Text("Powered by GOAT Audio Engine V4.2", style = MaterialTheme.typography.labelMedium, color = StudioCyan)
                        Text(strings.aboutLicenseTitle, style = MaterialTheme.typography.bodySmall, color = StudioEmerald)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    REPO_URL,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = StudioCyan,
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(REPO_URL)))
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("about_open_github_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = StudioAmber, contentColor = StudioObsidian),
                ) {
                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.aboutOpenGithub, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Third-party dependencies and their individual licenses
        item {
            StudioRackCard {
                Text(strings.aboutDepsTitle, style = MaterialTheme.typography.titleMedium, color = StudioCyan)
                Spacer(Modifier.height(8.dp))
                val deps = listOf(
                    "Jetpack Compose / AndroidX / Room / Material 3" to "Apache License 2.0",
                    "Kotlin Coroutines & Standard Library" to "Apache License 2.0",
                    "OkHttp & Retrofit & Moshi" to "Apache License 2.0",
                    "Firebase Android SDK & App Check" to "Apache License 2.0",
                    "Space Grotesk / Plus Jakarta Sans / JetBrains Mono" to "SIL Open Font License 1.1",
                )
                deps.forEach { (lib, lic) ->
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = StudioRack,
                        border = BorderStroke(1.dp, StudioHairline),
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(lib, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            Spacer(Modifier.width(8.dp))
                            Text(lic, style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = StudioEmerald)
                        }
                    }
                }
            }
        }

        // Model & API Licensing Separation Notice
        item {
            StudioRackCard(borderColor = StudioEmerald.copy(alpha = 0.35f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Verified, contentDescription = null, tint = StudioEmerald, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.aboutModelsTitle, style = MaterialTheme.typography.titleMedium, color = StudioEmerald)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    if (strings.lang == AppLanguage.TR) {
                        "GOAT Studio uygulama kaynak kodu Apache License 2.0 kapsamındadır. Ancak harici AI modelleri ve bulut API'leri (Google Gemini, OpenAI ChatGPT, Suno MCP, ACE Music ve isteğe bağlı üçüncü taraf ağırlıkları) kendi bireysel lisans, kullanım koşulları ve ücretlendirme politikalarına tabidir; Apache-2.0 olarak sunulmazlar."
                    } else {
                        "GOAT Studio application source code is licensed under Apache License 2.0. External AI models and cloud APIs (Google Gemini, OpenAI ChatGPT, Suno MCP, ACE Music, and optional third-party weights) are governed by their own respective licenses, terms of service, and billing policies — they are NOT redistributed as Apache-2.0."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Release Notes V2.0
        item {
            StudioRackCard {
                Text(strings.aboutReleaseNotes, style = MaterialTheme.typography.titleMedium, color = StudioAmber)
                Spacer(Modifier.height(6.dp))
                Text(
                    if (strings.lang == AppLanguage.TR) {
                        "• FL Studio Mobile ilhamlı responsive DAW (Yatay 3-sütun Mikser/Playlist/Rack, Dikey sekmeli panel).\n" +
                            "• Piano Roll MIDI editörü, Otomasyon eğrileri, Dalga Editörü, Dokunmatik Klavye & 8 Drum Pad.\n" +
                            "• Pop & EDM Stil ve Tempo Şablonları (Malbora Kazım dahil — BPM aralıklı, klonlamasız).\n" +
                            "• 11 gerçek DSP FX Preset paketi + özel preset kaydetme ve otomatik öneri.\n" +
                            "• 40-stem kategori yetenek haritalı Ses Araçları (Yerel DSP 4-stem dürüst bildirimiyle).\n" +
                            "• Model Hub (SHA-256 doğrulama, gizli anahtarsız config kopyalama) ve Harici Referanslar (YouTube/Spotify yalnızca link)."
                    } else {
                        "• FL Studio Mobile-inspired responsive DAW (Landscape 3-pane Mixer/Playlist/Rack, Portrait tabs).\n" +
                            "• Piano Roll MIDI editor, Automation curves, Wave Editor, Touch Keyboard & 8 Drum Pads.\n" +
                            "• Pop & EDM Style & Tempo Templates (incl. Malbora Kazım — BPM ranges, no cloning).\n" +
                            "• 11 real DSP FX Preset packs + custom preset saving & smart auto-recommendation.\n" +
                            "• Capability-aware 40-stem Separation Hub (honest 4-stem local DSP disclosure).\n" +
                            "• Model Hub (SHA-256 verification, zero-secret config snippets) & External Refs (links only)."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Credits
        item {
            StudioRackCard {
                Text(strings.aboutCreditsTitle, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    "GOAT Studio Community • calvinclaria-app/GoatXr-Studio\n" +
                        (if (strings.lang == AppLanguage.TR)
                            "Zorunlu abonelik yok. Yapay dışa aktarım kilidi yok. Önce yerel ve açık kaynak işleme."
                        else
                            "No mandatory subscriptions. No artificial export paywalls. Local-first open processing."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}
