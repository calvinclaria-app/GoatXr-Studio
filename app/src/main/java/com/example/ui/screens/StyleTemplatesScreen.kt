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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.GoatStrings
import com.example.domain.StyleCategory
import com.example.domain.StyleTemplate
import com.example.domain.StyleTemplates
import com.example.ui.components.SectionHeader
import com.example.ui.components.StudioRackCard
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioHairline
import com.example.ui.theme.StudioObsidian

@Composable
fun StyleTemplatesScreen(
    strings: GoatStrings,
    activeProjectName: String?,
    onApplyTemplate: (StyleTemplate, Float) -> Unit,
) {
    val isTr = strings.lang == AppLanguage.TR
    var selectedCategory by remember { mutableStateOf(StyleCategory.POP) }
    val templates = remember(selectedCategory) { StyleTemplates.byCategory(selectedCategory) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            SectionHeader(
                title = if (isTr) "Pop & EDM Stil Şablonları" else "Pop & EDM Style Templates",
                subtitle = if (isTr)
                    "Yapılandırılabilir BPM aralığı, groove, vokal rehberi ve FX zinciri"
                else
                    "Configurable BPM ranges, groove, vocal guidance & FX chains",
                icon = Icons.Rounded.AutoAwesome,
                accent = StudioAmber,
            )
        }

        item {
            StudioRackCard(borderColor = StudioEmerald.copy(alpha = 0.35f)) {
                Text(
                    if (isTr)
                        "Şeffaflık Bildirimi: Bu etiketler yalnızca müzikal düzenleme ve tempo referansıdır. Sanatçı sesi klonlamaz, telifli sample içermez ve varsayılan sabit BPM dayatmaz."
                    else
                        "Honesty Notice: Style labels are purely musical arrangement & tempo references. No voice cloning, no copyrighted samples, and no rigid hardcoded BPMs.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                activeProjectName?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (isTr) "Aktif Proje: $it" else "Active Project: $it",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = StudioCyan,
                    )
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StyleCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(if (isTr) cat.labelTr else cat.labelEn, fontWeight = FontWeight.SemiBold) },
                        modifier = Modifier.testTag("style_cat_${cat.name.lowercase()}"),
                    )
                }
            }
        }

        items(templates, key = { it.id }) { tpl ->
            var chosenBpm by remember(tpl.id) { mutableFloatStateOf(tpl.defaultBpm) }
            val accent = Color(tpl.accentHex)

            StudioRackCard(borderColor = accent.copy(alpha = 0.45f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tpl.name, style = MaterialTheme.typography.titleMedium, color = accent, fontWeight = FontWeight.Bold)
                        Text(
                            if (isTr) tpl.descriptionTr else tpl.descriptionEn,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = accent.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                    ) {
                        Text(
                            "${tpl.musicalKeySuggestion} ${tpl.scaleSuggestion}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            color = accent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        if (isTr) "BPM Aralığı: ${tpl.bpmMin.toInt()}–${tpl.bpmMax.toInt()}" else "BPM Range: ${tpl.bpmMin.toInt()}–${tpl.bpmMax.toInt()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        "${chosenBpm.toInt()} BPM • Swing ${tpl.swingPct}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = StudioAmber,
                    )
                }
                Slider(
                    value = chosenBpm,
                    onValueChange = { chosenBpm = it },
                    valueRange = tpl.bpmMin..tpl.bpmMax,
                    colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF101319),
                    border = BorderStroke(1.dp, StudioHairline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        TemplateMetaLine("Groove", tpl.grooveFeel)
                        TemplateMetaLine("Drums", tpl.drumPattern)
                        TemplateMetaLine("Bass", tpl.bassPattern)
                        TemplateMetaLine("Synth", tpl.synthCharacter)
                        TemplateMetaLine("Vocal", "${tpl.vocalRangeGuide} • ${tpl.vocalDelivery}")
                        TemplateMetaLine("Harmony", tpl.harmonyArrangement)
                        TemplateMetaLine("FX Chain", tpl.fxChainSummary)
                        TemplateMetaLine("EQ", "${tpl.eqSummary} • Width ${"%.2f".format(tpl.stereoWidth)}x")
                    }
                }

                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { onApplyTemplate(tpl, chosenBpm) },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("apply_style_${tpl.id}"),
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = StudioObsidian),
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (isTr) "Projeye Uygula (${chosenBpm.toInt()} BPM)" else "Apply to Project (${chosenBpm.toInt()} BPM)",
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun TemplateMetaLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(14.dp).padding(top = 2.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            "$label: ",
            style = MaterialTheme.typography.labelSmall,
            color = StudioCyan,
            fontWeight = FontWeight.Bold,
        )
        Text(
            value,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
    }
}
