package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.EnvironmentTime
import com.example.data.GameSettings
import com.example.data.GraphicsQuality
import com.example.ui.theme.ChakraPetchFamily
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.RajdhaniFamily
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalCrimson
import com.example.ui.theme.TacticalCyan
import com.example.ui.theme.TacticalObsidian
import com.example.ui.theme.TacticalSlate
import com.example.ui.theme.TacticalSurface
import com.example.ui.theme.TacticalTextMuted
import com.example.ui.theme.TacticalTextPrimary

@Composable
fun SettingsScreen(
    settings: GameSettings,
    onUpdateSettings: (GameSettings) -> Unit,
    onResetProgress: () -> Unit,
    onBack: () -> Unit
) {
    var showResetDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TacticalObsidian)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.size(48.dp).testTag("settings_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = TacticalTextPrimary
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "SYSTEM & GRAPHICS SETTINGS",
                fontFamily = ChakraPetchFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                color = TacticalTextPrimary
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Left Panel: Graphics & Environment
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(TacticalSlate)
                    .border(1.dp, TacticalBorder, RoundedCornerShape(14.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "RENDERING & ENVIRONMENT",
                    fontFamily = ChakraPetchFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = TacticalAmber
                )

                Text("GRAPHICS QUALITY PRESET", fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, color = TacticalTextMuted)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GraphicsQuality.entries.forEach { q ->
                        val active = settings.graphicsQuality == q
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) TacticalAmber else TacticalSurface)
                                .border(1.dp, if (active) TacticalAmber else TacticalBorder, RoundedCornerShape(8.dp))
                                .clickable { onUpdateSettings(settings.copy(graphicsQuality = q)) }
                        ) {
                            Text(
                                text = q.label,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = if (active) TacticalObsidian else TacticalTextPrimary
                            )
                        }
                    }
                }

                Text("COMBAT TIME OF DAY", fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, color = TacticalTextMuted)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EnvironmentTime.entries.forEach { t ->
                        val active = settings.environmentTime == t
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) TacticalCyan else TacticalSurface)
                                .border(1.dp, if (active) TacticalCyan else TacticalBorder, RoundedCornerShape(8.dp))
                                .clickable { onUpdateSettings(settings.copy(environmentTime = t)) }
                        ) {
                            Text(
                                text = t.label,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = if (active) TacticalObsidian else TacticalTextPrimary
                            )
                        }
                    }
                }

                Text(
                    text = "Draw Distance: ${settings.graphicsQuality.drawDistance.toInt()}m • Shadows: ${if (settings.graphicsQuality.renderShadows) "ON" else "OFF"} • Particle Pool: ${settings.graphicsQuality.maxParticles}",
                    fontFamily = RajdhaniFamily,
                    fontSize = 12.sp,
                    color = TacticalTextMuted
                )
            }

            // Right Panel: Controls, Audio & Save Data
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(TacticalSlate)
                    .border(1.dp, TacticalBorder, RoundedCornerShape(14.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "CONTROLS & AUDIO",
                    fontFamily = ChakraPetchFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = TacticalCyan
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("LOOK SENSITIVITY", fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, color = TacticalTextMuted)
                    Text(String.format("%.1fx", settings.sensitivity), fontFamily = JetBrainsMonoFamily, fontSize = 12.sp, color = TacticalAmber)
                }
                Slider(
                    value = settings.sensitivity,
                    onValueChange = { onUpdateSettings(settings.copy(sensitivity = it)) },
                    valueRange = 0.3f..2.5f,
                    colors = SliderDefaults.colors(thumbColor = TacticalAmber, activeTrackColor = TacticalAmber)
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("SFX SOUND VOLUME", fontFamily = JetBrainsMonoFamily, fontSize = 11.sp, color = TacticalTextMuted)
                    Text("${(settings.soundVolume * 100).toInt()}%", fontFamily = JetBrainsMonoFamily, fontSize = 12.sp, color = TacticalCyan)
                }
                Slider(
                    value = settings.soundVolume,
                    onValueChange = { onUpdateSettings(settings.copy(soundVolume = it)) },
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(thumbColor = TacticalCyan, activeTrackColor = TacticalCyan)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("INVERT Y-AXIS LOOK", fontFamily = RajdhaniFamily, fontWeight = FontWeight.SemiBold, color = TacticalTextPrimary)
                    Switch(
                        checked = settings.invertY,
                        onCheckedChange = { onUpdateSettings(settings.copy(invertY = it)) },
                        colors = SwitchDefaults.colors(checkedThumbColor = TacticalObsidian, checkedTrackColor = TacticalAmber)
                    )
                }

                OutlinedButton(
                    onClick = { showResetDialog = true },
                    modifier = Modifier.fillMaxWidth().height(44.dp)
                ) {
                    Text("RESET OFFLINE SAVE DATA", fontFamily = JetBrainsMonoFamily, fontSize = 12.sp, color = TacticalCrimson)
                }
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset Local Progress?", fontFamily = ChakraPetchFamily) },
            text = { Text("This clears unlocked levels, credits, and weapon unlocks stored offline.", fontFamily = RajdhaniFamily) },
            confirmButton = {
                Button(
                    onClick = {
                        onResetProgress()
                        showResetDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TacticalCrimson)
                ) {
                    Text("RESET")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("CANCEL")
                }
            }
        )
    }
}
