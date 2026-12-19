package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.MeterLevels
import com.example.domain.SongSection
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioBevel
import com.example.ui.theme.StudioCoral
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioHairline
import com.example.ui.theme.StudioModule
import com.example.ui.theme.StudioRack
import kotlin.math.max

@Composable
fun StudioRackCard(
    modifier: Modifier = Modifier,
    borderColor: Color = StudioHairline,
    backgroundColor: Color = StudioModule,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = backgroundColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content,
        )
    }
}

@Composable
fun MetricPill(
    label: String,
    value: String,
    accent: Color = StudioAmber,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = StudioRack,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    accent: Color = StudioAmber,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(Modifier.width(10.dp))
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (trailing != null) trailing()
    }
}

@Composable
fun WaveformCanvas(
    peaks: List<Float>,
    modifier: Modifier = Modifier,
    waveColor: Color = StudioAmber,
    playheadFraction: Float? = null,
    beatGridMs: List<Long> = emptyList(),
    onsetTimesMs: List<Long> = emptyList(),
    sections: List<SongSection> = emptyList(),
    durationMs: Long = 0L,
) {
    val safePeaks = if (peaks.isEmpty()) List(60) { 0.15f } else peaks
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val midY = h / 2f

        // Background section energy bands
        if (sections.isNotEmpty() && durationMs > 0L) {
            sections.forEachIndexed { idx, sec ->
                val x0 = (sec.startMs.toFloat() / durationMs).coerceIn(0f, 1f) * w
                val x1 = (sec.endMs.toFloat() / durationMs).coerceIn(0f, 1f) * w
                val tint = if (sec.label == "Chorus") StudioAmber else if (idx % 2 == 0) StudioCyan else Color.White
                drawRect(
                    color = tint.copy(alpha = 0.08f),
                    topLeft = Offset(x0, 0f),
                    size = Size((x1 - x0).coerceAtLeast(1f), h),
                )
            }
        }

        // Center baseline
        drawLine(
            color = StudioBevel.copy(alpha = 0.7f),
            start = Offset(0f, midY),
            end = Offset(w, midY),
            strokeWidth = 1f,
        )

        // Beat grid ticks
        if (beatGridMs.isNotEmpty() && durationMs > 0L) {
            beatGridMs.forEachIndexed { idx, bMs ->
                val x = (bMs.toFloat() / durationMs).coerceIn(0f, 1f) * w
                val isDownbeat = idx % 4 == 0
                drawLine(
                    color = (if (isDownbeat) StudioAmber else Color.White).copy(alpha = if (isDownbeat) 0.42f else 0.12f),
                    start = Offset(x, 0f),
                    end = Offset(x, h),
                    strokeWidth = if (isDownbeat) 1.5f else 1f,
                )
            }
        }

        // Mirrored waveform bars
        val count = safePeaks.size
        val step = w / count.toFloat()
        val barWidth = max(1.6f, step * 0.62f)
        val brush = Brush.verticalGradient(
            colors = listOf(
                waveColor.copy(alpha = 0.95f),
                waveColor.copy(alpha = 0.55f),
                waveColor.copy(alpha = 0.95f),
            )
        )
        for (i in 0 until count) {
            val amp = safePeaks[i].coerceIn(0.03f, 1f)
            val barH = max(4f, amp * h * 0.86f)
            val x = i * step + (step - barWidth) / 2f
            drawRoundRect(
                brush = brush,
                topLeft = Offset(x, midY - barH / 2f),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
        }

        // Detected onset transient markers
        if (onsetTimesMs.isNotEmpty() && durationMs > 0L) {
            onsetTimesMs.take(90).forEach { oMs ->
                val x = (oMs.toFloat() / durationMs).coerceIn(0f, 1f) * w
                drawCircle(
                    color = StudioCyan.copy(alpha = 0.85f),
                    radius = 2.6f,
                    center = Offset(x, h - 6f),
                )
            }
        }

        // Playhead line
        if (playheadFraction != null) {
            val px = playheadFraction.coerceIn(0f, 1f) * w
            drawLine(
                color = StudioCyan,
                start = Offset(px, 0f),
                end = Offset(px, h),
                strokeWidth = 3f,
            )
            drawCircle(
                color = StudioCyan,
                radius = 5f,
                center = Offset(px, 6f),
            )
        }
    }
}

@Composable
fun StereoVuMeter(
    levels: MeterLevels,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        MeterBar("L", levels.leftRms, levels.peakLeft)
        MeterBar("R", levels.rightRms, levels.peakRight)
    }
}

@Composable
private fun MeterBar(channel: String, rms: Float, peak: Float) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = channel,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(12.dp),
        )
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(StudioBevel.copy(alpha = 0.45f))
        ) {
            val fillW = size.width * rms.coerceIn(0f, 1f)
            val color = when {
                peak > 0.96f -> StudioCoral
                peak > 0.72f -> StudioAmber
                else -> StudioEmerald
            }
            if (fillW > 1f) {
                drawRoundRect(
                    color = color,
                    size = Size(fillW, size.height),
                    cornerRadius = CornerRadius(3f, 3f),
                )
            }
            if (peak > 0.05f) {
                val px = (size.width * peak.coerceIn(0f, 1f)).coerceAtMost(size.width - 2f)
                drawRect(
                    color = Color.White,
                    topLeft = Offset(px, 0f),
                    size = Size(2f, size.height),
                )
            }
        }
    }
}

@Composable
fun StudioStatusStrip(
    isBusy: Boolean,
    busyMessage: String,
    toastMessage: String?,
    errorMessage: String?,
    onDismiss: () -> Unit,
) {
    AnimatedVisibility(visible = isBusy || !toastMessage.isNullOrBlank() || !errorMessage.isNullOrBlank()) {
        val bgColor = when {
            !errorMessage.isNullOrBlank() -> StudioCoral.copy(alpha = 0.16f)
            isBusy -> StudioAmber.copy(alpha = 0.14f)
            else -> StudioEmerald.copy(alpha = 0.14f)
        }
        val fgColor = when {
            !errorMessage.isNullOrBlank() -> StudioCoral
            isBusy -> StudioAmber
            else -> StudioEmerald
        }
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            shape = RoundedCornerShape(12.dp),
            color = bgColor,
            border = BorderStroke(1.dp, fgColor.copy(alpha = 0.4f)),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = fgColor,
                        strokeWidth = 2.dp,
                    )
                    Spacer(Modifier.width(10.dp))
                } else {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(fgColor)
                    )
                    Spacer(Modifier.width(10.dp))
                }
                Text(
                    text = when {
                        !errorMessage.isNullOrBlank() -> errorMessage
                        isBusy -> busyMessage
                        else -> toastMessage.orEmpty()
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = fgColor,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!isBusy) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Dismiss message",
                            tint = fgColor,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RightsDisclosureCard(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = StudioRack,
        border = BorderStroke(1.dp, StudioHairline),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = null,
                tint = StudioCyan,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = "Rights & Licensing: Import copyrighted or copyright-free audio as user-provided input. Analysis runs independently without bypassing DRM or Content ID. Uploading audio does not grant distribution rights.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

fun formatTimeMs(ms: Long): String {
    val safe = ms.coerceAtLeast(0L)
    val totalSec = safe / 1000L
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    val tenths = (safe % 1000L) / 100L
    return "%02d:%02d.%d".format(mins, secs, tenths)
}

fun parseWaveformCsv(csv: String): List<Float> {
    if (csv.isBlank()) return emptyList()
    return csv.split(",").mapNotNull { it.trim().toFloatOrNull() }
}
