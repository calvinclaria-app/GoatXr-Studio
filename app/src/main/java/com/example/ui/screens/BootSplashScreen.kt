package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.GoatStrings
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StudioAbyss
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioObsidian
import kotlinx.coroutines.delay
import kotlin.math.sin

@Composable
fun BootSplashScreen(
    quote: String,
    strings: GoatStrings,
    onFinished: () -> Unit,
) {
    var progress by remember { mutableFloatStateOf(0f) }

    val waveAnim = rememberInfiniteTransition(label = "boot_wave")
    val phase by waveAnim.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "boot_phase",
    )

    LaunchedEffect(Unit) {
        val steps = 32
        repeat(steps) { idx ->
            progress = (idx + 1).toFloat() / steps.toFloat()
            delay(75L)
        }
        delay(220L)
        onFinished()
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF1A140A), StudioObsidian, StudioAbyss)
                )
            )
            .safeDrawingPadding()
            .clickable { onFinished() }
            .testTag("boot_splash_screen"),
    ) {
        val isLandscape = maxWidth > maxHeight

        val mascotBlock: @Composable (Modifier) -> Unit = { mod ->
            Column(
                modifier = mod,
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = Color(0xFF090B17),
                    border = BorderStroke(1.5.dp, StudioAmber.copy(alpha = 0.6f)),
                    shadowElevation = 18.dp,
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_goat_studio_fg),
                        contentDescription = "GOAT Studio mascot artwork",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(if (isLandscape) 148.dp else 178.dp),
                    )
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    text = "GOAT STUDIO",
                    style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                    color = StudioAmber,
                )
                Spacer(Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = StudioAmber.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, StudioAmber.copy(alpha = 0.45f)),
                ) {
                    Text(
                        text = "V2.0 • GOAT AUDIO ENGINE V3",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = StudioAmber,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }
            }
        }

        val quoteAndLoader: @Composable (Modifier) -> Unit = { mod ->
            Column(
                modifier = mod.padding(horizontal = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                // Animated audio waveform visualization
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    val bars = 36
                    val gap = size.width / bars
                    val barW = gap * 0.56f
                    val midY = size.height / 2f
                    for (i in 0 until bars) {
                        val norm = i.toFloat() / bars
                        val env = sin(norm * Math.PI).toFloat()
                        val amp = (0.2f + 0.8f * kotlin.math.abs(sin(phase + i * 0.42f))) * env
                        val barH = (size.height * amp).coerceAtLeast(6f)
                        val color = if (i % 5 == 0) StudioCyan else StudioAmber
                        drawRoundRect(
                            color = color.copy(alpha = 0.82f),
                            topLeft = Offset(i * gap + (gap - barW) / 2f, midY - barH / 2f),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                        )
                    }
                }

                Spacer(Modifier.height(22.dp))
                Text(
                    text = "“$quote”",
                    style = MaterialTheme.typography.titleMedium.copy(fontStyle = FontStyle.Italic),
                    color = Color(0xFFF4EFE4),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "— Malbora Kazım Edition",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                    color = StudioAmber.copy(alpha = 0.85f),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = strings.bootDisclaimer,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(28.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = StudioAmber,
                    trackColor = Color(0xFF262119),
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = strings.bootLoading,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = strings.bootTapToSkip,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = StudioCyan.copy(alpha = 0.8f),
                    )
                }
            }
        }

        if (isLandscape) {
            Row(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                mascotBlock(Modifier.weight(1f))
                Spacer(Modifier.width(20.dp))
                quoteAndLoader(Modifier.weight(1.2f))
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize().padding(vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Spacer(Modifier.height(16.dp))
                mascotBlock(Modifier.fillMaxWidth())
                quoteAndLoader(Modifier.fillMaxWidth())
            }
        }
    }
}
