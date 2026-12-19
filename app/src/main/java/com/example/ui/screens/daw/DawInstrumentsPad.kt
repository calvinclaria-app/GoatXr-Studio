package com.example.ui.screens.daw

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.DrumAndKeyboardSynth
import com.example.audio.DrumPadKind
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioHairline
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioRack

@Composable
fun DawInstrumentsPadPanel(
    isTr: Boolean,
    isRecordingMidi: Boolean,
    onToggleRecordMidi: () -> Unit,
    onTriggerKey: (midiPitch: Int, record: Boolean, velocity: Float) -> Unit,
    onTriggerDrum: (kind: DrumPadKind, record: Boolean, velocity: Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    var octave by remember { mutableIntStateOf(4) }
    var velocity by remember { mutableFloatStateOf(0.86f) }
    var showDrums by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(StudioRack)
            .border(1.dp, StudioHairline)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = !showDrums,
                    onClick = { showDrums = false },
                    label = { Text(if (isTr) "Klavye" else "Keys", fontSize = 11.sp) },
                    modifier = Modifier.testTag("daw_tab_keys"),
                )
                FilterChip(
                    selected = showDrums,
                    onClick = { showDrums = true },
                    label = { Text("Drum Pads", fontSize = 11.sp) },
                    modifier = Modifier.testTag("daw_tab_drums"),
                )
                FilterChip(
                    selected = isRecordingMidi,
                    onClick = onToggleRecordMidi,
                    label = { Text(if (isRecordingMidi) "● REC" else "MIDI REC", fontSize = 11.sp) },
                    modifier = Modifier.testTag("daw_midi_rec_toggle"),
                )
            }
            if (!showDrums) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = StudioObsidian,
                        border = BorderStroke(1.dp, StudioHairline),
                        modifier = Modifier
                            .clickable { octave = (octave - 1).coerceAtLeast(2) }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    ) { Text("Oct-", fontSize = 11.sp, fontFamily = MonoFontFamily) }
                    Text("C$octave", fontSize = 11.sp, color = StudioAmber, fontFamily = MonoFontFamily)
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = StudioObsidian,
                        border = BorderStroke(1.dp, StudioHairline),
                        modifier = Modifier
                            .clickable { octave = (octave + 1).coerceAtMost(6) }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    ) { Text("Oct+", fontSize = 11.sp, fontFamily = MonoFontFamily) }
                }
            }
        }

        // Velocity bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("VEL ${(velocity * 100).toInt()}%", fontSize = 10.sp, fontFamily = MonoFontFamily, color = StudioCyan)
            Spacer(Modifier.width(8.dp))
            Slider(
                value = velocity,
                onValueChange = { velocity = it },
                valueRange = 0.2f..1.0f,
                modifier = Modifier.weight(1f).height(24.dp),
                colors = SliderDefaults.colors(thumbColor = StudioCyan, activeTrackColor = StudioCyan),
            )
        }

        if (!showDrums) {
            // Touch Piano Keyboard (12 semitones + top C)
            val baseMidi = (octave + 1) * 12
            val keys = (0..12).map { baseMidi + it }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                keys.forEach { midi ->
                    val name = DrumAndKeyboardSynth.noteName(midi)
                    val isSharp = name.contains("#")
                    Box(
                        modifier = Modifier
                            .width(if (isSharp) 38.dp else 48.dp)
                            .fillMaxHeight(if (isSharp) 0.72f else 1f)
                            .clip(RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp, topStart = 3.dp, topEnd = 3.dp))
                            .background(if (isSharp) Color(0xFF1A1E28) else Color(0xFFEAECEF))
                            .border(
                                1.dp,
                                if (isSharp) StudioCyan.copy(alpha = 0.45f) else StudioHairline,
                                RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp, topStart = 3.dp, topEnd = 3.dp),
                            )
                            .clickable { onTriggerKey(midi, isRecordingMidi, velocity) }
                            .testTag("piano_key_$midi"),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        Text(
                            name,
                            fontSize = 9.sp,
                            fontFamily = MonoFontFamily,
                            color = if (isSharp) StudioCyan else StudioObsidian,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 5.dp),
                        )
                    }
                }
            }
        } else {
            // 8-Pad Drum Grid (2 x 4)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val rows = DrumPadKind.entries.chunked(4)
                rows.forEach { rowPads ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        rowPads.forEach { pad ->
                            val accent = Color(pad.colorHex)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = accent.copy(alpha = 0.16f),
                                border = BorderStroke(1.5.dp, accent.copy(alpha = 0.75f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .clickable { onTriggerDrum(pad, isRecordingMidi, velocity) }
                                    .testTag("drum_pad_${pad.name.lowercase()}"),
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Text(pad.label, color = accent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    Text("M${pad.midiPitch}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp, fontFamily = MonoFontFamily)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
