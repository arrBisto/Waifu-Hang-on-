package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.GameSettings
import com.example.data.QualityLevel
import com.example.data.SteerMode
import com.example.ui.components.DemonButton
import com.example.ui.components.DemonPanelBox
import com.example.ui.components.chamferedShape
import com.example.ui.components.drawDemonFrame
import com.example.ui.theme.CarbonBorder
import com.example.ui.theme.CarbonPanel
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.DemonGlow
import com.example.ui.theme.EmberGold
import com.example.ui.theme.HudTextPrimary
import com.example.ui.theme.HudTextSecondary
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.PlasmaCyan
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    settings: GameSettings,
    hasGyroSensor: Boolean,
    onUpdateSettings: (GameSettings) -> Unit,
    onCalibrateGyro: () -> Unit,
    onOpenControlEditor: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(ObsidianVoid, Color(0xFF180C16), ObsidianVoid))
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.btn_back), tint = HudTextPrimary)
                    }
                    Text(
                        text = "SETTINGS & AUDIO",
                        fontFamily = OrbitronFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = HudTextPrimary
                    )
                }

                DemonButton(
                    label = "EDIT CONTROLS",
                    icon = Icons.Default.Tune,
                    accent = NeonCrimson,
                    primary = true,
                    cutPx = 10f,
                    fontSize = 10.sp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
                    onClick = onOpenControlEditor,
                    modifier = Modifier.testTag("settings_edit_controls_btn")
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                // LEFT COLUMN: Controls, Units, Quality
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        SettingsSectionCard("SPEED UNITS & DISPLAY") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Speedometer Units", fontFamily = ChakraPetchFontFamily, color = HudTextPrimary, fontSize = 12.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    UnitChip("MPH", !settings.useKmh) { onUpdateSettings(settings.copy(useKmh = false)) }
                                    UnitChip("KM/H", settings.useKmh) { onUpdateSettings(settings.copy(useKmh = true)) }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            ToggleRow("Show FPS Counter (120Hz)", settings.showFps) {
                                onUpdateSettings(settings.copy(showFps = it))
                            }
                            ToggleRow("Haptic Vibration", settings.hapticsEnabled) {
                                onUpdateSettings(settings.copy(hapticsEnabled = it))
                            }
                        }
                    }

                    item {
                        SettingsSectionCard("STEERING & GYROSCOPE") {
                            Text(
                                text = if (hasGyroSensor) "Gyro / Tilt sensor detected" else "No tilt sensor — touch buttons recommended",
                                fontFamily = ChakraPetchFontFamily,
                                fontSize = 10.sp,
                                color = if (hasGyroSensor) PlasmaCyan else EmberGold
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SteerMode.entries.forEach { mode ->
                                    UnitChip(mode.label, settings.steerMode == mode, modifier = Modifier.weight(1f)) {
                                        onUpdateSettings(settings.copy(steerMode = mode))
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            SliderRow("Gyro Sensitivity", settings.gyroSensitivity, 0.5f..2.2f, "${(settings.gyroSensitivity * 100).roundToInt()}%") {
                                onUpdateSettings(settings.copy(gyroSensitivity = it))
                            }
                            DemonButton(
                                label = "CALIBRATE NEUTRAL TILT",
                                accent = PlasmaCyan,
                                cutPx = 8f,
                                fontSize = 9.sp,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                onClick = onCalibrateGyro
                            )
                        }
                    }
                }

                // RIGHT COLUMN: Graphics Quality & Audio Mixer
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        SettingsSectionCard("VFX & RENDER QUALITY") {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                QualityLevel.entries.forEach { q ->
                                    UnitChip(q.label, settings.quality == q, modifier = Modifier.weight(1f)) {
                                        onUpdateSettings(settings.copy(quality = q))
                                    }
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Draw distance: ${settings.quality.drawDistance} segs • VFX cap: ${settings.quality.maxParticles}",
                                fontFamily = ChakraPetchFontFamily,
                                fontSize = 10.sp,
                                color = HudTextSecondary
                            )
                        }
                    }

                    item {
                        SettingsSectionCard("AUDIO MIXER") {
                            SliderRow("Music (BGM)", settings.musicVolume, 0f..1f, "${(settings.musicVolume * 100).roundToInt()}%") {
                                onUpdateSettings(settings.copy(musicVolume = it))
                            }
                            SliderRow("Engine Pitch Synth", settings.engineVolume, 0f..1f, "${(settings.engineVolume * 100).roundToInt()}%") {
                                onUpdateSettings(settings.copy(engineVolume = it))
                            }
                            SliderRow("SFX (Drift/Crash/NOS)", settings.sfxVolume, 0f..1f, "${(settings.sfxVolume * 100).roundToInt()}%") {
                                onUpdateSettings(settings.copy(sfxVolume = it))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(title: String, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(chamferedShape(14f))
            .drawBehind {
                drawDemonFrame(accent = NeonCrimson, cutPx = 14f, fillAlpha = 0.92f)
            }
            .padding(12.dp)
    ) {
        Text(
            text = title,
            fontFamily = OrbitronFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = DemonGlow,
            letterSpacing = 1.sp
        )
        Spacer(Modifier.height(8.dp))
        content()
    }
}

@Composable
private fun UnitChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    DemonButton(
        label = label,
        accent = if (selected) NeonCrimson else CarbonBorder,
        primary = selected,
        cutPx = 8f,
        fontSize = 9.sp,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 7.dp),
        onClick = onClick,
        modifier = modifier
    )
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontFamily = ChakraPetchFontFamily, color = HudTextPrimary, fontSize = 12.sp)
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = NeonCrimson)
        )
    }
}

@Composable
private fun SliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueLabel: String,
    onChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontFamily = ChakraPetchFontFamily, color = HudTextPrimary, fontSize = 11.sp)
            Text(valueLabel, fontFamily = OrbitronFontFamily, color = EmberGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = NeonCrimson, activeTrackColor = NeonCrimson)
        )
    }
}
