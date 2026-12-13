package com.example.ui.screens

import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.SoundEngine
import com.example.data.BikeComputedStats
import com.example.data.ControlButtonId
import com.example.data.ControlLayoutConfig
import com.example.data.GameSettings
import com.example.data.RaceResultSummary
import com.example.data.StageSpec
import com.example.data.SteerMode
import com.example.input.TiltInputController
import com.example.physics.RaceEngine
import com.example.physics.RaceInput
import com.example.rendering.RoadCanvas
import androidx.compose.foundation.layout.PaddingValues
import com.example.ui.components.DemonButton
import com.example.ui.components.DemonHudOverlay
import com.example.ui.components.DemonPanelBox
import com.example.ui.components.chamferedShape
import com.example.ui.theme.CarbonPanel
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.DemonGlow
import com.example.ui.theme.EmberGold
import com.example.ui.theme.HudTextPrimary
import com.example.ui.theme.HudTextSecondary
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.PlasmaCyan

@Composable
fun RaceScreen(
    stage: StageSpec,
    riderName: String,
    stats: BikeComputedStats,
    settings: GameSettings,
    layout: ControlLayoutConfig,
    highScoreInitial: Long,
    previousBestSec: Float?,
    soundEngine: SoundEngine,
    tiltController: TiltInputController,
    onRaceComplete: (RaceResultSummary) -> Unit,
    onRetry: () -> Unit,
    onNextStage: (() -> Unit)?,
    onOpenControlEditor: () -> Unit,
    onExitToMenu: () -> Unit
) {
    val context = LocalContext.current

    fun vibrateBurst(durationMs: Long, amplitude: Int) {
        if (!settings.hapticsEnabled) return
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(durationMs)
            }
        }
    }

    val engine = remember(stage.id) {
        RaceEngine(
            stage = stage,
            stats = stats,
            highScoreInitial = highScoreInitial,
            onCheckpoint = {
                soundEngine.playCheckpoint()
                vibrateBurst(65, 160)
            },
            onCrash = {
                soundEngine.playCrash()
                vibrateBurst(180, 255)
            },
            onNosIgnite = {
                soundEngine.playNosIgnition()
                vibrateBurst(50, 200)
            },
            onStageClear = {
                soundEngine.playStageClear()
                vibrateBurst(120, 220)
            }
        )
    }

    var pressedButtons by remember { mutableStateOf<Set<ControlButtonId>>(emptySet()) }
    var frameTick by remember { mutableLongStateOf(0L) }
    var hudState by remember { mutableStateOf(engine.buildHudSnapshot(60, highScoreInitial)) }
    var resultReported by remember { mutableStateOf(false) }
    var resultSummary by remember { mutableStateOf<RaceResultSummary?>(null) }
    var paused by remember { mutableStateOf(false) }

    BackHandler {
        if (resultSummary != null) {
            onExitToMenu()
        } else {
            paused = !paused
            engine.paused = paused
        }
    }

    // Start & stop hardware tilt sensor cleanly with this screen
    DisposableEffect(settings.steerMode) {
        val useTilt = settings.steerMode != SteerMode.TOUCH_ONLY
        if (useTilt) {
            tiltController.start()
            tiltController.calibrateCenter()
        }
        onDispose {
            tiltController.stop()
            soundEngine.updateRaceState(false, 0f, 0f, false, false, stage.theme)
        }
    }

    // High-refresh-rate game loop (supports 60Hz, 90Hz, 120Hz+ ROG Phone 5s!)
    LaunchedEffect(engine, paused) {
        var lastNanos = 0L
        var fpsFrames = 0
        var fpsTimer = 0f
        var currentFps = 60

        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos == 0L) {
                    lastNanos = nanos
                    return@withFrameNanos
                }
                val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = nanos

                fpsFrames++
                fpsTimer += dt
                if (fpsTimer >= 0.45f) {
                    currentFps = (fpsFrames / fpsTimer).toInt().coerceIn(1, 240)
                    fpsFrames = 0
                    fpsTimer = 0f
                }

                // Combine gyroscope & touch steering cleanly
                val touchSteer = when {
                    ControlButtonId.LEFT in pressedButtons -> -1f
                    ControlButtonId.RIGHT in pressedButtons -> 1f
                    else -> 0f
                }
                val gyroSteer = if (settings.steerMode != SteerMode.TOUCH_ONLY) {
                    tiltController.getSteerInput(settings.gyroSensitivity)
                } else 0f

                val combinedSteer = when (settings.steerMode) {
                    SteerMode.TOUCH_ONLY -> touchSteer
                    SteerMode.GYRO_ONLY -> gyroSteer
                    SteerMode.GYRO_AND_TOUCH -> if (touchSteer != 0f) touchSteer else gyroSteer
                }

                engine.paused = paused
                engine.step(
                    rawDt = dt,
                    input = RaceInput(
                        steerAxis = combinedSteer,
                        throttle = ControlButtonId.THROTTLE in pressedButtons,
                        brake = ControlButtonId.BRAKE in pressedButtons,
                        drift = ControlButtonId.DRIFT in pressedButtons,
                        nos = ControlButtonId.NOS in pressedButtons
                    ),
                    maxParticles = settings.quality.maxParticles
                )

                // Sync synthesized engine audio live
                soundEngine.updateRaceState(
                    active = !paused && !engine.finished && !engine.gameOver,
                    rpm = engine.rpmRatio,
                    speed = (engine.speedMph / stats.topSpeedMph).coerceIn(0f, 1.3f),
                    isNos = engine.isNosActive,
                    isDrift = engine.isDrifting,
                    theme = stage.theme
                )

                // Check race finish / game over transition once
                if (!resultReported && (engine.finished || engine.gameOver)) {
                    resultReported = true
                    val summary = engine.buildResultSummary(previousBestSec, highScoreInitial)
                    resultSummary = summary
                    onRaceComplete(summary)
                }

                frameTick++
                // Push HUD snapshot cleanly (~30Hz keeps Compose light while Canvas runs full 120Hz!)
                if (frameTick % 2L == 0L || engine.finished || engine.gameOver) {
                    hudState = engine.buildHudSnapshot(currentFps, highScoreInitial)
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(ObsidianVoid)) {
        // Pseudo-3D OutRun renderer running at display native refresh rate (up to 120Hz!)
        RoadCanvas(
            engine = engine,
            quality = settings.quality,
            frameTick = frameTick
        )

        // Demon Rider angular HUD + multi-touch controls
        if (resultSummary == null) {
            DemonHudOverlay(
                hud = hudState,
                riderName = riderName,
                useKmh = settings.useKmh,
                showFps = settings.showFps,
                layout = layout,
                pressedButtons = pressedButtons,
                onButtonPressChange = { id, down ->
                    pressedButtons = if (down) pressedButtons + id else pressedButtons - id
                },
                onToggleLights = { engine.toggleLights() },
                onPause = {
                    paused = true
                    engine.paused = true
                }
            )
        }

        // Pause Overlay
        if (paused && resultSummary == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianVoid.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center
            ) {
                DemonPanelBox(
                    accent = NeonCrimson,
                    cutPx = 18f,
                    showHorns = true,
                    contentPadding = PaddingValues(20.dp),
                    modifier = Modifier.width(320.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "PAUSED",
                            fontFamily = OrbitronFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp,
                            color = HudTextPrimary,
                            letterSpacing = 2.sp
                        )
                        DemonButton(
                            label = "RESUME",
                            icon = Icons.Default.PlayArrow,
                            accent = NeonCrimson,
                            primary = true,
                            onClick = { paused = false; engine.paused = false },
                            modifier = Modifier.fillMaxWidth().testTag("pause_resume_btn")
                        )
                        DemonButton(
                            label = "CALIBRATE GYRO & RESUME",
                            accent = PlasmaCyan,
                            fontSize = 9.sp,
                            onClick = { tiltController.calibrateCenter(); paused = false; engine.paused = false },
                            modifier = Modifier.fillMaxWidth()
                        )
                        DemonButton(
                            label = "EDIT CONTROLS",
                            icon = Icons.Default.Tune,
                            accent = EmberGold,
                            fontSize = 10.sp,
                            onClick = onOpenControlEditor,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DemonButton(
                                label = "RETRY",
                                icon = Icons.Default.Replay,
                                accent = HudTextPrimary,
                                fontSize = 10.sp,
                                onClick = onRetry,
                                modifier = Modifier.weight(1f)
                            )
                            DemonButton(
                                label = "MENU",
                                icon = Icons.Default.Home,
                                accent = DemonGlow,
                                fontSize = 10.sp,
                                onClick = onExitToMenu,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Stage Clear / Game Over Result Modal
        resultSummary?.let { res ->
            val accent = if (res.cleared) EmberGold else NeonCrimson
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianVoid.copy(alpha = 0.78f)),
                contentAlignment = Alignment.Center
            ) {
                DemonPanelBox(
                    accent = accent,
                    cutPx = 20f,
                    showHorns = true,
                    contentPadding = PaddingValues(20.dp),
                    modifier = Modifier.width(400.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (res.cleared) Icons.Default.EmojiEvents else Icons.Default.Warning,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = if (res.cleared) "STAGE CLEAR!" else "TIME UP",
                            fontFamily = OrbitronFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp,
                            color = accent,
                            letterSpacing = 2.sp
                        )
                        Text(
                            text = "${res.stage.code} / ${res.stage.name}",
                            fontFamily = ChakraPetchFontFamily,
                            fontSize = 12.sp,
                            color = HudTextSecondary
                        )

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            ResultStat("SCORE", "%,d".format(res.score), HudTextPrimary)
                            ResultStat("TIME", "%.1fs".format(res.elapsedSec), PlasmaCyan)
                            ResultStat("PEAK", if (settings.useKmh) "${(res.maxSpeedMph * 1.609f).toInt()} KM/H" else "${res.maxSpeedMph} MPH", DemonGlow)
                            ResultStat("EARNED", "+%,d CR".format(res.creditsEarned), EmberGold)
                        }

                        Spacer(Modifier.height(4.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DemonButton(
                                label = "MENU",
                                accent = HudTextPrimary,
                                fontSize = 10.sp,
                                onClick = onExitToMenu,
                                modifier = Modifier.weight(1f)
                            )
                            DemonButton(
                                label = "RETRY",
                                accent = PlasmaCyan,
                                fontSize = 10.sp,
                                onClick = onRetry,
                                modifier = Modifier.weight(1f)
                            )
                            if (res.cleared && onNextStage != null) {
                                DemonButton(
                                    label = "NEXT STAGE",
                                    accent = NeonCrimson,
                                    primary = true,
                                    fontSize = 10.sp,
                                    onClick = onNextStage,
                                    modifier = Modifier.weight(1.3f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, fontFamily = ChakraPetchFontFamily, fontSize = 9.sp, color = HudTextSecondary)
        Text(value, fontFamily = OrbitronFontFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = color)
    }
}
