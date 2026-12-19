package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.ai.DeviceCompatibilityReport
import com.example.ai.ModelHubManager
import com.example.core.AppLanguage
import com.example.core.GoatStrings
import com.example.data.local.LocalModelEntity
import com.example.domain.AiProviderType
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
fun ModelHubScreen(
    strings: GoatStrings,
    models: List<LocalModelEntity>,
    deviceReport: DeviceCompatibilityReport,
    availableStorageBytes: Long,
    onImportModelFile: (LocalModelEntity, Uri) -> Unit,
    onVerifyModel: (LocalModelEntity) -> Unit,
    onRemoveModel: (LocalModelEntity) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val isTr = strings.lang == AppLanguage.TR
    val context = LocalContext.current
    var pendingImportModel by remember { mutableStateOf<LocalModelEntity?>(null) }

    val modelPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val target = pendingImportModel
        if (uri != null && target != null) {
            onImportModelFile(target, uri)
        }
        pendingImportModel = null
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            SectionHeader(
                title = "Model Hub",
                subtitle = if (isTr)
                    "Açık ağırlıklı model kataloğu, SHA-256 doğrulama & anahtarsız config kopyalama"
                else
                    "Model catalogue, SHA-256 integrity verification & zero-secret setup snippets",
                icon = Icons.Rounded.Memory,
                accent = StudioCyan,
            )
        }

        // Device Hardware & Storage Check
        item {
            StudioRackCard(borderColor = StudioEmerald.copy(alpha = 0.45f)) {
                Text(
                    if (isTr) "Cihaz Uyumluluğu & Depolama" else "Hardware Compatibility & Storage",
                    style = MaterialTheme.typography.titleSmall,
                    color = StudioEmerald,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "${deviceReport.summary} • ${if (isTr) "Boş Alan" else "Free Storage"}: ${ModelHubManager.formatBytes(availableStorageBytes)}",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    if (isTr)
                        "APK içine büyük telifli ağırlıklar gömülmez. Harici modeller yalnızca lisansını kontrol edip kendi dosyanızı içe aktardığınızda doğrulanır."
                    else
                        "No large external neural weights are bundled in the APK. Import licensed weights locally to verify SHA-256 integrity.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Model Catalogue
        items(models, key = { it.modelId }) { m ->
            val ramOk = deviceReport.totalRamMb >= m.minRamMb
            val statusColor = when (m.status) {
                "VERIFIED" -> StudioEmerald
                "CORRUPT" -> StudioCoral
                else -> StudioAmber
            }
            StudioRackCard(borderColor = statusColor.copy(alpha = 0.45f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(m.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "${m.modelId} • v${m.version} • ${m.license} • ${ModelHubManager.formatBytes(m.sizeBytes)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            color = StudioCyan,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = statusColor.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, statusColor),
                    ) {
                        Text(m.status, style = MaterialTheme.typography.labelSmall, color = statusColor, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(m.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                Text(
                    "RAM req: ${m.minRamMb} MB (${if (ramOk) "OK" else "Low RAM warning"})${if (m.verifiedSha256.isNotBlank()) " • SHA-256: ${m.verifiedSha256.take(14)}…" else ""}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = if (ramOk) MaterialTheme.colorScheme.onSurfaceVariant else StudioCoral,
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!m.localPath.startsWith("internal://")) {
                        Button(
                            onClick = {
                                pendingImportModel = m
                                modelPicker.launch(arrayOf("*/*"))
                            },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("model_import_${m.modelId}"),
                            colors = ButtonDefaults.buttonColors(containerColor = StudioAmber, contentColor = StudioObsidian),
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isTr) "Dosya Seç" else "Import File")
                        }
                    }
                    OutlinedButton(
                        onClick = { onVerifyModel(m) },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("model_verify_${m.modelId}"),
                    ) {
                        Icon(Icons.Rounded.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("SHA-256")
                    }
                    if (!m.localPath.startsWith("internal://") && m.localPath.isNotBlank()) {
                        IconButton(onClick = { onRemoveModel(m) }, modifier = Modifier.testTag("model_remove_${m.modelId}")) {
                            Icon(Icons.Rounded.Delete, contentDescription = strings.delete, tint = StudioCoral)
                        }
                    }
                }
            }
        }

        // Zero-Secret Provider Configuration Snippets
        item {
            Text(
                if (isTr) "Kopyalanabilir Yapılandırma (API Anahtarsız)" else "Copyable Config Snippets (Zero Secrets)",
                style = MaterialTheme.typography.titleMedium,
                color = StudioAmber,
            )
        }
        items(AiProviderType.entries, key = { it.name }) { provider ->
            val snippet = remember(provider) { ModelHubManager.buildSafeConfigSnippet(provider) }
            StudioRackCard(borderColor = StudioHairline) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(provider.label, style = MaterialTheme.typography.titleSmall, color = StudioCyan)
                        Text(provider.authMethods, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedButton(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("${provider.label} config", snippet))
                            onShowMessage(
                                if (isTr) "${provider.label} güvenli snippet kopyalandı (API anahtarı içermez)."
                                else "Copied safe snippet for ${provider.label} (no API keys included)."
                            )
                        },
                        modifier = Modifier.height(48.dp).testTag("copy_snippet_${provider.name.lowercase()}"),
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isTr) "Kopyala" else "Copy")
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    snippet,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
