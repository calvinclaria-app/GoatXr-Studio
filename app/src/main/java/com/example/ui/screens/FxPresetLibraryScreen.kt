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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.audio.DspEffects
import com.example.core.AppLanguage
import com.example.core.GoatStrings
import com.example.data.local.CustomFxPresetEntity
import com.example.data.local.TrackEntity
import com.example.domain.FxPresetCategory
import com.example.domain.FxPresetLibrary
import com.example.domain.TrackFxSettings
import com.example.domain.TrackType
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
fun FxPresetLibraryScreen(
    strings: GoatStrings,
    tracks: List<TrackEntity>,
    customPresets: List<CustomFxPresetEntity>,
    activePresetId: String,
    onApplyPreset: (trackId: Long, presetId: String, fx: TrackFxSettings, name: String) -> Unit,
    onSaveCustomPreset: (name: String, category: String, description: String, fx: TrackFxSettings) -> Unit,
    onDeleteCustomPreset: (CustomFxPresetEntity) -> Unit,
) {
    val isTr = strings.lang == AppLanguage.TR
    var selectedTrackId by remember(tracks) { mutableStateOf(tracks.firstOrNull()?.id) }
    var filterCategory by remember { mutableStateOf<FxPresetCategory?>(null) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var newPresetName by remember { mutableStateOf("") }

    val selectedTrack = tracks.firstOrNull { it.id == selectedTrackId } ?: tracks.firstOrNull()
    val smartRecommendation = remember(selectedTrack?.trackType, selectedTrack?.name) {
        val type = selectedTrack?.let { runCatching { TrackType.valueOf(it.trackType) }.getOrNull() } ?: TrackType.VOCAL_LEAD
        FxPresetLibrary.recommendPresetFor(type, selectedTrack?.name.orEmpty())
    }

    if (showSaveDialog && selectedTrack != null) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text(if (isTr) "Özel FX Preset Kaydet" else "Save Custom FX Preset") },
            text = {
                OutlinedTextField(
                    value = newPresetName,
                    onValueChange = { newPresetName = it },
                    label = { Text(if (isTr) "Preset Adı" else "Preset Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("fx_custom_name_input"),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val fx = TrackFxSettings(
                            eqLowDb = selectedTrack.eqLowDb,
                            eqMidDb = selectedTrack.eqMidDb,
                            eqHighDb = selectedTrack.eqHighDb,
                            graphicEqBandsDb = DspEffects.parseGraphicEqCsv(selectedTrack.graphicEqCsv),
                            bassEnhance = selectedTrack.bassEnhance,
                            subBassMix = selectedTrack.subBassMix,
                            compThresholdDb = selectedTrack.compThresholdDb,
                            compRatio = selectedTrack.compRatio,
                            compEnabled = selectedTrack.compEnabled,
                            reverbMix = selectedTrack.reverbMix,
                            delayMs = selectedTrack.delayMs,
                            delayFeedback = selectedTrack.delayFeedback,
                            delayMix = selectedTrack.delayMix,
                            chorusMix = selectedTrack.chorusMix,
                            saturationDrive = selectedTrack.saturationDrive,
                            stereoWidth = selectedTrack.stereoWidth,
                            noiseGateDb = selectedTrack.noiseGateDb,
                        )
                        onSaveCustomPreset(
                            newPresetName.ifBlank { "${selectedTrack.name} Custom" },
                            FxPresetCategory.CUSTOM.name,
                            "Saved from track '${selectedTrack.name}'",
                            fx,
                        )
                        newPresetName = ""
                        showSaveDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StudioAmber, contentColor = StudioObsidian),
                ) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text(strings.cancel) }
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
                title = if (isTr) "Otomatik FX Preset Kütüphanesi" else "Automatic FX Preset Library",
                subtitle = if (isTr)
                    "11 gerçek DSP preset paketi + özel preset kaydetme (onaysız üzerine yazmaz)"
                else
                    "11 real DSP preset packs + custom presets (never overwrites without approval)",
                icon = Icons.Rounded.Tune,
                accent = StudioCyan,
            )
        }

        // Target Track Picker
        if (tracks.isNotEmpty()) {
            item {
                StudioRackCard {
                    Text(strings.instSelectTrack, style = MaterialTheme.typography.titleSmall, color = StudioAmber)
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(tracks, key = { it.id }) { t ->
                            FilterChip(
                                selected = selectedTrack?.id == t.id,
                                onClick = { selectedTrackId = t.id },
                                label = { Text(t.name) },
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { showSaveDialog = true },
                            enabled = selectedTrack != null,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("fx_save_custom_button"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isTr) "Mevcut Ayarı Kaydet" else "Save Current")
                        }
                        OutlinedButton(
                            onClick = {
                                selectedTrack?.let {
                                    onApplyPreset(it.id, "reset", FxPresetLibrary.defaultResetSettings(), "Default Flat")
                                }
                            },
                            enabled = selectedTrack != null,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("fx_reset_default_button"),
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isTr) "Varsayılana Sıfırla" else "Reset Flat")
                        }
                    }
                }
            }

            // Smart Recommendation Banner
            item {
                StudioRackCard(borderColor = StudioEmerald.copy(alpha = 0.5f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = StudioEmerald)
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (isTr) "Önerilen Preset: ${smartRecommendation.name}" else "Recommended: ${smartRecommendation.name}",
                                style = MaterialTheme.typography.titleSmall,
                                color = StudioEmerald,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                if (isTr) smartRecommendation.descriptionTr else smartRecommendation.descriptionEn,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            selectedTrack?.let {
                                onApplyPreset(it.id, smartRecommendation.id, smartRecommendation.settings, smartRecommendation.name)
                            }
                        },
                        enabled = selectedTrack != null,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("fx_apply_recommended_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = StudioEmerald, contentColor = StudioObsidian),
                    ) {
                        Text(
                            if (isTr) "Öneriyi Onayla ve Uygula" else "Approve & Apply Recommendation",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        // Category Filter Chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = filterCategory == null,
                        onClick = { filterCategory = null },
                        label = { Text(if (isTr) "Tümü (${FxPresetLibrary.builtInPresets.size})" else "All (${FxPresetLibrary.builtInPresets.size})") },
                    )
                }
                items(FxPresetCategory.entries.filter { it != FxPresetCategory.CUSTOM }) { cat ->
                    FilterChip(
                        selected = filterCategory == cat,
                        onClick = { filterCategory = cat },
                        label = { Text(if (isTr) cat.labelTr else cat.labelEn) },
                    )
                }
            }
        }

        // Built-in Presets
        val visibleBuiltIn = FxPresetLibrary.builtInPresets.filter { filterCategory == null || it.category == filterCategory }
        items(visibleBuiltIn, key = { it.id }) { preset ->
            val isActive = activePresetId == preset.id
            StudioRackCard(borderColor = if (isActive) StudioAmber.copy(alpha = 0.7f) else StudioHairline) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(preset.name, style = MaterialTheme.typography.titleMedium, color = if (isActive) StudioAmber else MaterialTheme.colorScheme.onSurface)
                        Text(if (isTr) preset.descriptionTr else preset.descriptionEn, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = StudioCyan.copy(alpha = 0.14f),
                    ) {
                        Text(
                            if (isTr) preset.category.labelTr else preset.category.labelEn,
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioCyan,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "EQ ${"%.1f".format(preset.settings.eqLowDb)}/${"%.1f".format(preset.settings.eqMidDb)}/${"%.1f".format(preset.settings.eqHighDb)} dB • " +
                        "Rev ${(preset.settings.reverbMix * 100).toInt()}% • Dly ${(preset.settings.delayMix * 100).toInt()}% • " +
                        "Bass ${(preset.settings.bassEnhance * 100).toInt()}% • Sat ${(preset.settings.saturationDrive * 100).toInt()}% • W ${"%.2f".format(preset.settings.stereoWidth)}x",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            selectedTrack?.let { onApplyPreset(it.id, preset.id, preset.settings, preset.name) }
                        },
                        enabled = selectedTrack != null,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("apply_${preset.id}"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isActive) StudioAmber else StudioCyan,
                            contentColor = StudioObsidian,
                        ),
                    ) {
                        Text(strings.apply, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            onSaveCustomPreset("${preset.name} Copy", FxPresetCategory.CUSTOM.name, "Duplicated built-in preset", preset.settings)
                        },
                        modifier = Modifier.height(48.dp),
                    ) {
                        Text(strings.duplicate)
                    }
                }
            }
        }

        // Saved Custom Presets
        if (customPresets.isNotEmpty()) {
            item {
                Text(
                    if (isTr) "Özel Kayıtlı Presetler (${customPresets.size})" else "Saved Custom Presets (${customPresets.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = StudioAmber,
                )
            }
            items(customPresets, key = { it.id }) { cp ->
                val fx = TrackFxSettings(
                    eqLowDb = cp.eqLowDb, eqMidDb = cp.eqMidDb, eqHighDb = cp.eqHighDb,
                    graphicEqBandsDb = DspEffects.parseGraphicEqCsv(cp.graphicEqCsv),
                    bassEnhance = cp.bassEnhance, subBassMix = cp.subBassMix,
                    compThresholdDb = cp.compThresholdDb, compRatio = cp.compRatio, compEnabled = cp.compEnabled,
                    reverbMix = cp.reverbMix, delayMs = cp.delayMs, delayFeedback = cp.delayFeedback, delayMix = cp.delayMix,
                    chorusMix = cp.chorusMix, saturationDrive = cp.saturationDrive, stereoWidth = cp.stereoWidth,
                    noiseGateDb = cp.noiseGateDb, limiterCeilingDb = cp.limiterCeilingDb, limiterEnabled = cp.limiterEnabled,
                )
                StudioRackCard(borderColor = Color(0xFF9C7AFF).copy(alpha = 0.45f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cp.name, style = MaterialTheme.typography.titleSmall, color = Color(0xFF9C7AFF))
                            Text(cp.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onDeleteCustomPreset(cp) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = strings.delete, tint = StudioCoral)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Button(
                        onClick = {
                            selectedTrack?.let { onApplyPreset(it.id, "custom_${cp.id}", fx, cp.name) }
                        },
                        enabled = selectedTrack != null,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Text(strings.apply)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
