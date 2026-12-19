package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.DeviceCompatibilityReport
import com.example.core.AppLanguage
import com.example.core.GoatStrings
import com.example.domain.AiProviderType
import com.example.domain.CostTier
import com.example.domain.EngineJobRecord
import com.example.domain.ProviderConnectionState
import com.example.domain.ProviderStatusInfo
import com.example.ui.StudioSettings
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
fun AiProviderManagerScreen(
    settings: StudioSettings,
    strings: GoatStrings,
    statuses: List<ProviderStatusInfo>,
    deviceReport: DeviceCompatibilityReport,
    jobs: List<EngineJobRecord>,
    onSaveSettings: (StudioSettings) -> Unit,
    onDisconnect: (AiProviderType) -> Unit,
    onRefreshStatuses: () -> Unit,
    onCancelJob: (String) -> Unit,
    onClearJobs: () -> Unit,
) {
    val context = LocalContext.current
    var draft by remember(settings) { mutableStateOf(settings) }
    var expandedProvider by remember { mutableStateOf<AiProviderType?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            SectionHeader(
                title = strings.pmTitle,
                subtitle = strings.pmSubtitle,
                icon = Icons.Rounded.AutoAwesome,
                accent = StudioCyan,
                trailing = {
                    IconButton(
                        onClick = onRefreshStatuses,
                        modifier = Modifier.testTag("pm_refresh_button"),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = strings.pmCheckStatus, tint = StudioCyan)
                    }
                },
            )
        }

        // Security Notice
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = StudioRack,
                border = BorderStroke(1.dp, StudioEmerald.copy(alpha = 0.35f)),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = StudioEmerald, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(strings.pmSecurityNotice, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // Device Compatibility
        item {
            StudioRackCard(borderColor = StudioAmber.copy(alpha = 0.32f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Memory, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (strings.lang == AppLanguage.TR) "Cihaz Uyumluluk Kontrolü" else "Device Compatibility",
                        style = MaterialTheme.typography.titleSmall,
                        color = StudioAmber,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    deviceReport.summary,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // All 7 Modular Providers
        items(statuses, key = { it.type.name }) { info ->
            val p = info.type
            val isActive = settings.activeProvider == p
            val isExpanded = expandedProvider == p
            val stateColor = when (info.state) {
                ProviderConnectionState.CONNECTED -> StudioEmerald
                ProviderConnectionState.AUTH_REQUIRED -> StudioAmber
                ProviderConnectionState.DISCONNECTED -> MaterialTheme.colorScheme.onSurfaceVariant
                ProviderConnectionState.UNAVAILABLE -> StudioCoral
            }
            val stateLabel = when (info.state) {
                ProviderConnectionState.CONNECTED -> strings.pmConnected
                ProviderConnectionState.AUTH_REQUIRED -> strings.pmAuthRequired
                ProviderConnectionState.DISCONNECTED -> strings.pmDisconnected
                ProviderConnectionState.UNAVAILABLE -> strings.pmUnavailable
            }
            val costColor = when (p.costTier) {
                CostTier.FREE_LOCAL -> StudioEmerald
                CostTier.PROVIDER_CREDITS -> StudioCyan
                CostTier.EXTERNAL_API_BILLING -> StudioAmber
            }
            val costLabel = if (strings.lang == AppLanguage.TR) p.costTier.labelTr else p.costTier.labelEn

            StudioRackCard(
                borderColor = if (isActive) StudioAmber.copy(alpha = 0.7f) else StudioHairline,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(p.label, style = MaterialTheme.typography.titleMedium, color = if (isActive) StudioAmber else MaterialTheme.colorScheme.onSurface)
                            if (isActive) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = StudioAmber.copy(alpha = 0.16f),
                                ) {
                                    Text(
                                        strings.active,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StudioAmber,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                        Text(p.badge, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = stateColor.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, stateColor.copy(alpha = 0.45f)),
                    ) {
                        Text(
                            stateLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = stateColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            maxLines = 1,
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                Text(info.statusDetail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                Text(
                    "${p.authMethods} • ${if (p.supportsAudioGeneration) (if (strings.lang == AppLanguage.TR) "Ses Üretimi: Destekli (API)" else "Audio Render: API-capable") else (if (strings.lang == AppLanguage.TR) "Metin/Analiz (vokal ses üretmez)" else "Text/Analysis only (no vocal render)")}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = if (p.supportsAudioGeneration) StudioEmerald else StudioAmber,
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = costColor.copy(alpha = 0.12f),
                    ) {
                        Text(
                            costLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = costColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                    Text(
                        info.estimatedCostNote,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = { onSaveSettings(settings.copy(activeProvider = p)) },
                        enabled = !isActive,
                        modifier = Modifier.weight(1f).testTag("pm_activate_${p.name.lowercase()}"),
                        colors = ButtonDefaults.buttonColors(containerColor = StudioAmber, contentColor = StudioObsidian),
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isActive) strings.active else strings.apply, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    if (p.requiresApiKey) {
                        OutlinedButton(
                            onClick = { expandedProvider = if (isExpanded) null else p },
                            modifier = Modifier.testTag("pm_config_${p.name.lowercase()}"),
                        ) {
                            Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isExpanded) strings.close else "Key")
                        }
                    }
                    if (p.officialDocsUrl != null) {
                        IconButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(p.officialDocsUrl)))
                                }
                            },
                        ) {
                            Icon(Icons.Rounded.OpenInNew, contentDescription = "Open official docs", tint = StudioCyan, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                if (isExpanded && p.requiresApiKey) {
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        when (p) {
                            AiProviderType.OPENAI_COMPATIBLE -> {
                                OutlinedTextField(
                                    value = draft.openAiApiKey,
                                    onValueChange = { draft = draft.copy(openAiApiKey = it) },
                                    label = { Text(strings.pmApiKeyLabel) },
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                OutlinedTextField(
                                    value = draft.openAiModel,
                                    onValueChange = { draft = draft.copy(openAiModel = it) },
                                    label = { Text(strings.pmModelLabel) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            AiProviderType.SUNO_WORKFLOW -> {
                                OutlinedTextField(
                                    value = draft.sunoMcpToken,
                                    onValueChange = { draft = draft.copy(sunoMcpToken = it) },
                                    label = { Text("Suno MCP Token (api.suno.com/mcp)") },
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            AiProviderType.ACE_MUSIC -> {
                                OutlinedTextField(
                                    value = draft.aceMusicApiKey,
                                    onValueChange = { draft = draft.copy(aceMusicApiKey = it) },
                                    label = { Text(strings.pmApiKeyLabel) },
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                OutlinedTextField(
                                    value = draft.aceMusicEndpoint,
                                    onValueChange = { draft = draft.copy(aceMusicEndpoint = it) },
                                    label = { Text(strings.pmEndpointLabel) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            AiProviderType.EXTERNAL_MODEL_B -> {
                                OutlinedTextField(
                                    value = draft.externalModelBName,
                                    onValueChange = { draft = draft.copy(externalModelBName = it) },
                                    label = { Text(strings.pmModelLabel) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                OutlinedTextField(
                                    value = draft.externalModelBEndpoint,
                                    onValueChange = { draft = draft.copy(externalModelBEndpoint = it) },
                                    label = { Text(strings.pmEndpointLabel) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                OutlinedTextField(
                                    value = draft.externalModelBApiKey,
                                    onValueChange = { draft = draft.copy(externalModelBApiKey = it) },
                                    label = { Text(strings.pmApiKeyLabel) },
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            else -> Unit
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    onSaveSettings(draft.copy(activeProvider = p))
                                    expandedProvider = null
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = StudioEmerald, contentColor = StudioObsidian),
                            ) {
                                Text(strings.pmConnect, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    onDisconnect(p)
                                    expandedProvider = null
                                },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = StudioCoral),
                                border = BorderStroke(1.dp, StudioCoral.copy(alpha = 0.5f)),
                            ) {
                                Text(strings.pmDisconnect)
                            }
                        }
                    }
                }
            }
        }

        // Processing Queue
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("${strings.pmQueueTitle} (${jobs.size})", style = MaterialTheme.typography.titleMedium)
                if (jobs.isNotEmpty()) {
                    OutlinedButton(onClick = onClearJobs) {
                        Icon(Icons.Rounded.ClearAll, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.pmClearQueue)
                    }
                }
            }
        }
        if (jobs.isEmpty()) {
            item {
                Text(
                    if (strings.lang == AppLanguage.TR) "Aktif veya tamamlanmış motor görevi yok." else "No active or completed engine jobs yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(jobs, key = { it.id }) { job ->
                val color = when (job.status) {
                    "RUNNING" -> StudioAmber
                    "DONE" -> StudioEmerald
                    "CANCELLED" -> StudioCyan
                    else -> StudioCoral
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = StudioRack,
                    border = BorderStroke(1.dp, color.copy(alpha = 0.35f)),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier.size(8.dp).clip(RoundedCornerShape(4.dp)).background(color)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${job.title} • ${job.status}", style = MaterialTheme.typography.titleSmall, color = color)
                            Text(
                                "${job.provider}${if (job.detail.isNotBlank()) " — ${job.detail}" else ""}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (job.status == "RUNNING") {
                            IconButton(onClick = { onCancelJob(job.id) }) {
                                Icon(Icons.Rounded.Cancel, contentDescription = "Cancel job", tint = StudioCoral)
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}
