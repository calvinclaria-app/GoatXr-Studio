package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.local.EvaluationLogEntity
import com.example.data.local.ModelVersionEntity
import com.example.domain.AiProviderType
import com.example.domain.AiTaskState
import com.example.ui.StudioSettings
import com.example.ui.components.MetricPill
import com.example.ui.components.SectionHeader
import com.example.ui.components.StudioRackCard
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCoral
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioHairline
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioRack
import com.example.ui.theme.StudioViolet

@Composable
fun ModelLabScreen(
    versions: List<ModelVersionEntity>,
    logs: List<EvaluationLogEntity>,
    benchmarkRunning: Boolean,
    lastBenchmarkDelta: Pair<Float, Float>?,
    aiAdviceState: AiTaskState<String>,
    onRunBenchmark: () -> Unit,
    onActivateVersion: (ModelVersionEntity) -> Unit,
    onRequestAdvice: () -> Unit,
    onClearLogs: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            SectionHeader(
                title = "Model Lab",
                subtitle = "Controlled quality improvement • Versioned & reversible",
                icon = Icons.Rounded.Science,
                accent = StudioViolet,
            )
        }

        // Real Self-Evaluation Benchmark Runner
        item {
            StudioRackCard(borderColor = StudioEmerald.copy(alpha = 0.4f)) {
                Text("Live Alignment Benchmark", style = MaterialTheme.typography.titleMedium, color = StudioEmerald)
                Text(
                    "Synthesizes a ground-truth 120 BPM beat + deliberately drifted vocal pair and measures real onset-error reduction on this device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                if (lastBenchmarkDelta != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricPill("BEFORE", "${"%.1f".format(lastBenchmarkDelta.first)} ms", StudioCoral, Modifier.weight(1f))
                        MetricPill("AFTER", "${"%.1f".format(lastBenchmarkDelta.second)} ms", StudioEmerald, Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(10.dp))
                }
                Button(
                    onClick = onRunBenchmark,
                    enabled = !benchmarkRunning,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("model_lab_benchmark_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = StudioEmerald, contentColor = StudioObsidian),
                ) {
                    if (benchmarkRunning) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = StudioObsidian, strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Running DSP Benchmark...", fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Run Validation Benchmark", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Version Registry & Rollback
        item {
            Text("Versioned Engine Registry (Rollback Ready)", style = MaterialTheme.typography.titleMedium)
        }
        items(versions, key = { it.versionId }) { v ->
            StudioRackCard(borderColor = if (v.isActive) StudioAmber.copy(alpha = 0.55f) else StudioHairline) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(v.displayName, style = MaterialTheme.typography.titleSmall, color = if (v.isActive) StudioAmber else MaterialTheme.colorScheme.onSurface)
                        Text(
                            "${v.versionId} • BPM Acc ${"%.1f".format(v.bpmAccuracyPct)}%${if (v.avgAlignmentErrorMs > 0f) " • Err ${"%.1f".format(v.avgAlignmentErrorMs)}ms" else ""}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (v.isActive) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = StudioAmber.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, StudioAmber),
                        ) {
                            Text("ACTIVE", style = MaterialTheme.typography.labelSmall, color = StudioAmber, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                        }
                    } else {
                        OutlinedButton(onClick = { onActivateVersion(v) }) {
                            Text(if (v.isRollbackTarget) "Rollback" else "Activate")
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(v.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // AI Improvement Recommendations
        item {
            StudioRackCard(borderColor = StudioViolet.copy(alpha = 0.4f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Improvement Proposals", style = MaterialTheme.typography.titleMedium, color = StudioViolet)
                    Button(
                        onClick = onRequestAdvice,
                        enabled = aiAdviceState !is AiTaskState.Loading,
                        colors = ButtonDefaults.buttonColors(containerColor = StudioViolet, contentColor = MaterialTheme.colorScheme.onBackground),
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Analyze")
                    }
                }
                Spacer(Modifier.height(8.dp))
                when (aiAdviceState) {
                    is AiTaskState.Idle -> Text(
                        "Models are never silently updated or trained on uploaded audio without explicit authorization. Tap Analyze to review logged metrics.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    is AiTaskState.Loading -> Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = StudioViolet, strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(aiAdviceState.status, style = MaterialTheme.typography.bodySmall, color = StudioViolet)
                    }
                    is AiTaskState.Streaming -> Text(aiAdviceState.partialText, style = MaterialTheme.typography.bodySmall, color = StudioCyan)
                    is AiTaskState.Error -> Text(aiAdviceState.message, style = MaterialTheme.typography.bodySmall, color = StudioCoral)
                    is AiTaskState.Success -> Text(aiAdviceState.data, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        // Evaluation & Telemetry Logs
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Evaluation & Error Logs (${logs.size})", style = MaterialTheme.typography.titleMedium)
                if (logs.isNotEmpty()) {
                    IconButton(onClick = onClearLogs) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Clear logs", tint = StudioCoral)
                    }
                }
            }
        }
        if (logs.isEmpty()) {
            item {
                Text(
                    "No consented logs recorded yet. Run a benchmark or opt in to telemetry in Settings.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(logs.take(15), key = { it.id }) { log ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = StudioRack,
                    border = BorderStroke(1.dp, StudioHairline),
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("${log.category} • ${log.modelVersion}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = StudioCyan)
                        Text(log.summary, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
fun SettingsScreen(
    settings: StudioSettings,
    strings: com.example.core.GoatStrings,
    onSetLanguage: (com.example.core.AppLanguage) -> Unit,
    onSaveSettings: (StudioSettings) -> Unit,
    onNavigate: (com.example.domain.StudioDestination) -> Unit,
) {
    var draft by remember(settings) { mutableStateOf(settings) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            SectionHeader(
                title = strings.settingsTitle,
                subtitle = strings.settingsSubtitle,
                icon = Icons.Rounded.Settings,
                accent = StudioCyan,
            )
        }

        // Interface Language Selector (Turkish default / English)
        item {
            StudioRackCard(borderColor = StudioAmber.copy(alpha = 0.45f)) {
                Text(strings.settingsLangTitle, style = MaterialTheme.typography.titleMedium, color = StudioAmber)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    com.example.core.AppLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = settings.language == lang,
                            onClick = { onSetLanguage(lang) },
                            label = { Text(lang.displayName, fontWeight = FontWeight.SemiBold) },
                            modifier = Modifier.testTag("settings_lang_${lang.code}"),
                        )
                    }
                }
            }
        }

        // Region & Legal Availability (no location permissions requested!)
        item {
            val activeRegion = com.example.ai.ModelHubManager.profileFor(settings.regionCountryCode)
            StudioRackCard(borderColor = StudioEmerald.copy(alpha = 0.4f)) {
                Text(
                    if (strings.lang == com.example.core.AppLanguage.TR) "Bölge & Yasal Uygunluk" else "Region & Legal Availability",
                    style = MaterialTheme.typography.titleMedium,
                    color = StudioEmerald,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    if (strings.lang == com.example.core.AppLanguage.TR)
                        "Konum izni istenmez. Dil, milliyet veya Almanca (de) ayarı nedeniyle asla engelleme yapılmaz. Yerel ses düzenleme her yerde açıktır."
                    else
                        "No location permission required. Never blocks solely on nationality, language, or German locale. Local editing stays enabled everywhere.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(com.example.ai.ModelHubManager.supportedRegions, key = { it.countryCode }) { r ->
                        FilterChip(
                            selected = settings.regionCountryCode == r.countryCode,
                            onClick = { draft = draft.copy(regionCountryCode = r.countryCode); onSaveSettings(draft) },
                            label = { Text(r.countryName) },
                            modifier = Modifier.testTag("region_chip_${r.countryCode}"),
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                activeRegion.providerNotes.forEach { (prov, note) ->
                    Text(
                        "• ${prov.label}: $note",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Quick Links to AI Provider Manager & About/Open Source Declaration
        item {
            StudioRackCard {
                Button(
                    onClick = { onNavigate(com.example.domain.StudioDestination.AI_MODELS) },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_open_providers_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = StudioCyan, contentColor = StudioObsidian),
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.settingsOpenProviders, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { onNavigate(com.example.domain.StudioDestination.ABOUT) },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_open_about_button"),
                ) {
                    Icon(Icons.Rounded.Verified, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.settingsOpenAbout)
                }
            }
        }

        // Audio Engine Preferences
        item {
            StudioRackCard {
                Text(strings.settingsAudioPref, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Text("Default Project Sample Rate", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(44100, 48000).forEach { sr ->
                        FilterChip(
                            selected = draft.defaultSampleRate == sr,
                            onClick = { draft = draft.copy(defaultSampleRate = sr) },
                            label = { Text("${sr / 1000.0} kHz", fontFamily = MonoFontFamily) },
                        )
                    }
                }
            }
        }

        // Consent & Privacy
        item {
            StudioRackCard {
                Text(strings.settingsConsentTitle, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                ConsentRow(
                    title = "Preserve Original Recordings",
                    subtitle = "Always keep unedited source WAV files intact on alignment & editing.",
                    checked = draft.preserveOriginalBackups,
                    onChecked = { draft = draft.copy(preserveOriginalBackups = it) },
                )
                ConsentRow(
                    title = "Log Anonymized Technical Errors",
                    subtitle = "Local Model Lab error logging only — never uploads audio.",
                    checked = draft.consentErrorTelemetry,
                    onChecked = { draft = draft.copy(consentErrorTelemetry = it) },
                )
                ConsentRow(
                    title = "Record Alignment Evaluation Metrics",
                    subtitle = "Save user-approved ms error improvements inside Model Lab.",
                    checked = draft.consentFeedbackEvaluation,
                    onChecked = { draft = draft.copy(consentFeedbackEvaluation = it) },
                )
            }
        }

        item {
            Button(
                onClick = { onSaveSettings(draft) },
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("settings_save_button"),
                colors = ButtonDefaults.buttonColors(containerColor = StudioAmber, contentColor = StudioObsidian),
            ) {
                Text(strings.settingsSaveBtn, fontWeight = FontWeight.Bold)
            }
        }

        item {
            StudioRackCard(borderColor = StudioEmerald.copy(alpha = 0.3f)) {
                Text("GOAT STUDIO V4.2 • AUDIO ENGINE V4.2", style = MaterialTheme.typography.labelSmall, color = StudioEmerald)
                Spacer(Modifier.height(4.dp))
                Text(
                    "No mandatory subscriptions. No artificial export paywalls. Local DSP processing runs free on your device. No training on uploaded recordings without explicit authorization.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun ConsentRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChecked: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onChecked)
    }
}
