package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ProjectEntity
import com.example.domain.StudioDestination
import com.example.ui.components.MetricPill
import com.example.ui.components.SectionHeader
import com.example.ui.components.StudioRackCard
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioHairline
import com.example.ui.theme.StudioModule
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Equalizer
import com.example.core.GoatStrings
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioViolet

@Composable
fun HomeScreen(
    strings: GoatStrings,
    activeProject: ProjectEntity?,
    recentProjects: List<ProjectEntity>,
    activeProviderLabel: String,
    onNavigate: (StudioDestination) -> Unit,
    onOpenProject: (Long) -> Unit,
    onImportBeatClick: () -> Unit,
    onLoadReferenceSession: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Hero Studio Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(216.dp)
                    .clip(RoundedCornerShape(22.dp))
            ) {
                Image(
                    painter = painterResource(R.drawable.img_studio_hero),
                    contentDescription = "GOAT Studio mixing console banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    StudioObsidian.copy(alpha = 0.28f),
                                    StudioObsidian.copy(alpha = 0.72f),
                                    StudioObsidian.copy(alpha = 0.96f),
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(R.drawable.ic_goat_studio_fg),
                                contentDescription = "GOAT Studio logo",
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "GOAT STUDIO",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = Color.White,
                                )
                                Text(
                                    text = strings.engineBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioAmber,
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = StudioEmerald.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, StudioEmerald.copy(alpha = 0.45f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Verified,
                                    contentDescription = null,
                                    tint = StudioEmerald,
                                    modifier = Modifier.size(13.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = strings.noSubscription,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioEmerald,
                                )
                            }
                        }
                    }

                    Column {
                        Text(
                            text = strings.tagline,
                            style = MaterialTheme.typography.displayMedium,
                            color = Color.White,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = strings.homeHeroSub,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Primary CTAs
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = { onNavigate(StudioDestination.NEW_PROJECT) },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("home_new_project_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StudioAmber,
                        contentColor = StudioObsidian,
                    ),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.homeNewProject, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onImportBeatClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("home_import_beat_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.65f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = StudioCyan),
                ) {
                    Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.homeImportBeat, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Active Session Status Card
        if (activeProject != null) {
            item {
                StudioRackCard(borderColor = StudioAmber.copy(alpha = 0.35f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ACTIVE SESSION",
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioAmber,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = activeProject.name,
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Button(
                            onClick = { onNavigate(StudioDestination.DAW) },
                            modifier = Modifier.testTag("home_resume_daw_button"),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = StudioCyan,
                                contentColor = StudioObsidian,
                            ),
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Open DAW", fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MetricPill("BPM", "%.1f".format(activeProject.bpm), StudioAmber, Modifier.weight(1f))
                        MetricPill("KEY", "${activeProject.musicalKey} ${activeProject.scale.take(3)}", StudioCyan, Modifier.weight(1f))
                        MetricPill("ENGINE", activeProviderLabel.substringBefore(" "), StudioEmerald, Modifier.weight(1f))
                    }
                }
            }
        } else {
            // Instant playable reference session card (transparently labeled!)
            item {
                StudioRackCard(borderColor = StudioCyan.copy(alpha = 0.3f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(StudioCyan.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = StudioCyan)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Test Alignment Instantly", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Generates a real playable synthesized beat + slightly off-time vocal guide to audition BPM detection & Auto-Align.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onLoadReferenceSession,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("home_load_ref_session_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StudioCyan,
                            contentColor = StudioObsidian,
                        ),
                    ) {
                        Text("Load Playable Reference Session", fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Studio Modules Grid (V2.0 / Engine V3)
        item {
            SectionHeader(
                title = strings.homeModulesTitle,
                subtitle = strings.homeModulesSub,
            )
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ModuleTile(
                        title = strings.navAiModels,
                        subtitle = "7 adapters • cost gate • queue",
                        icon = Icons.Rounded.AutoAwesome,
                        accent = StudioViolet,
                        onClick = { onNavigate(StudioDestination.AI_MODELS) },
                        modifier = Modifier.weight(1f).testTag("tile_ai_models"),
                    )
                    ModuleTile(
                        title = strings.navInstruments,
                        subtitle = "Synth • Bass • 7-band EQ • FX",
                        icon = Icons.Rounded.Equalizer,
                        accent = StudioAmber,
                        onClick = { onNavigate(StudioDestination.INSTRUMENTS) },
                        modifier = Modifier.weight(1f).testTag("tile_instruments"),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ModuleTile(
                        title = strings.navAudioTools,
                        subtitle = "Stems & batch converter",
                        icon = Icons.Rounded.Build,
                        accent = StudioCyan,
                        onClick = { onNavigate(StudioDestination.AUDIO_TOOLS) },
                        modifier = Modifier.weight(1f).testTag("tile_audio_tools"),
                    )
                    ModuleTile(
                        title = strings.navExport,
                        subtitle = "WAV/FLAC/AAC & ZIP backup",
                        icon = Icons.Rounded.Download,
                        accent = StudioEmerald,
                        onClick = { onNavigate(StudioDestination.EXPORT_BACKUP) },
                        modifier = Modifier.weight(1f).testTag("tile_export_backup"),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ModuleTile(
                        title = strings.navBeatAnalyzer,
                        subtitle = "BPM, key, sections & AI notes",
                        icon = Icons.Rounded.GraphicEq,
                        accent = StudioAmber,
                        onClick = { onNavigate(StudioDestination.ANALYZER) },
                        modifier = Modifier.weight(1f).testTag("tile_beat_analyzer"),
                    )
                    ModuleTile(
                        title = strings.navVocalStudio,
                        subtitle = "Record, align & blueprints",
                        icon = Icons.Rounded.Mic,
                        accent = StudioCyan,
                        onClick = { onNavigate(StudioDestination.VOCAL_STUDIO) },
                        modifier = Modifier.weight(1f).testTag("tile_vocal_studio"),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ModuleTile(
                        title = strings.navDaw,
                        subtitle = "Split, trim, FX rack & mix",
                        icon = Icons.Rounded.Tune,
                        accent = StudioEmerald,
                        onClick = { onNavigate(StudioDestination.DAW) },
                        modifier = Modifier.weight(1f).testTag("tile_multitrack_daw"),
                    )
                    ModuleTile(
                        title = strings.navModelLab,
                        subtitle = "Benchmarks, versions & rollback",
                        icon = Icons.Rounded.Science,
                        accent = StudioViolet,
                        onClick = { onNavigate(StudioDestination.MODEL_LAB) },
                        modifier = Modifier.weight(1f).testTag("tile_model_lab"),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ModuleTile(
                        title = strings.navStyleTemplates,
                        subtitle = "Pop & EDM BPM range presets",
                        icon = Icons.Rounded.AutoAwesome,
                        accent = StudioAmber,
                        onClick = { onNavigate(StudioDestination.STYLE_TEMPLATES) },
                        modifier = Modifier.weight(1f).testTag("tile_style_templates"),
                    )
                    ModuleTile(
                        title = strings.navFxPresets,
                        subtitle = "11 DSP packs & custom save",
                        icon = Icons.Rounded.Tune,
                        accent = StudioCyan,
                        onClick = { onNavigate(StudioDestination.FX_PRESETS) },
                        modifier = Modifier.weight(1f).testTag("tile_fx_presets"),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ModuleTile(
                        title = strings.navModelHub,
                        subtitle = "SHA-256 & safe snippets",
                        icon = Icons.Rounded.Verified,
                        accent = StudioEmerald,
                        onClick = { onNavigate(StudioDestination.MODEL_HUB) },
                        modifier = Modifier.weight(1f).testTag("tile_model_hub"),
                    )
                    ModuleTile(
                        title = strings.navExternalRefs,
                        subtitle = "YouTube & Spotify links only",
                        icon = Icons.Rounded.AudioFile,
                        accent = StudioViolet,
                        onClick = { onNavigate(StudioDestination.EXTERNAL_REFS) },
                        modifier = Modifier.weight(1f).testTag("tile_external_refs"),
                    )
                }
            }
        }

        // Recent Projects
        item {
            SectionHeader(
                title = "Recent Sessions",
                subtitle = if (recentProjects.isEmpty()) "Saved locally on your device" else "${recentProjects.size} local project(s)",
            )
        }

        if (recentProjects.isEmpty()) {
            item {
                StudioRackCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(R.drawable.img_empty_studio),
                            contentDescription = "Empty studio desk",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(76.dp)
                                .clip(RoundedCornerShape(12.dp)),
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("No saved sessions yet", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Start a new session, import any MP3/WAV/FLAC/M4A/AAC/OGG beat, or load the playable reference kit.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        } else {
            items(recentProjects.take(5), key = { it.id }) { proj ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onOpenProject(proj.id) },
                    shape = RoundedCornerShape(14.dp),
                    color = StudioModule,
                    border = BorderStroke(1.dp, StudioHairline),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(StudioAmber.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(proj.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${proj.genre} • ${"%.1f".format(proj.bpm)} BPM • ${proj.musicalKey} ${proj.scale}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Open project",
                            tint = StudioAmber,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun ModuleTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = StudioModule,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.24f)),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.height(10.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
