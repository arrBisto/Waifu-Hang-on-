package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ControlButtonId
import com.example.data.ControlLayoutConfig
import com.example.data.RaceBannerType
import com.example.data.RaceHudState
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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

fun chamferedShape(cutPx: Float = 18f) = GenericShape { size, _ ->
    val c = cutPx.coerceAtMost(size.minDimension * 0.35f)
    moveTo(c, 0f)
    lineTo(size.width - c, 0f)
    lineTo(size.width, c)
    lineTo(size.width, size.height - c)
    lineTo(size.width - c, size.height)
    lineTo(c, size.height)
    lineTo(0f, size.height - c)
    lineTo(0f, c)
    close()
}

fun angledPlateShape(skewPx: Float = 22f) = GenericShape { size, _ ->
    val s = skewPx.coerceAtMost(size.width * 0.14f)
    moveTo(s, 0f)
    lineTo(size.width, 0f)
    lineTo(size.width - s, size.height)
    lineTo(0f, size.height)
    close()
}

@Composable
fun DemonHudOverlay(
    hud: RaceHudState,
    riderName: String,
    useKmh: Boolean,
    showFps: Boolean,
    layout: ControlLayoutConfig,
    pressedButtons: Set<ControlButtonId>,
    onButtonPressChange: (ControlButtonId, Boolean) -> Unit,
    onToggleLights: () -> Unit,
    onPause: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseAnim = rememberInfiniteTransition(label = "hud_pulse")
    val pulse by pulseAnim.animateFloat(
        initialValue = 0.62f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
        label = "pulse"
    )

    Box(modifier = modifier.fillMaxSize()) {
        // Top HUD row styled directly from the Demon Rider HUD concept sheet
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                RacerProfileModule(
                    riderName = riderName,
                    position = hud.position,
                    shield = hud.shieldMeter,
                    nos = hud.nosMeter
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp)
                ) {
                    TopTelemetryBar(
                        highScore = hud.highScore,
                        score = hud.score,
                        timeRemaining = hud.timeRemaining,
                        stageCode = hud.stageCode,
                        stageName = hud.stageName,
                        pulse = pulse
                    )
                    Spacer(Modifier.height(4.dp))
                    StageProgressBar(
                        progress = hud.progress,
                        checkpoints = hud.checkpointPositions,
                        modifier = Modifier
                            .fillMaxWidth(0.9f)
                            .height(16.dp)
                    )
                }

                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        if (showFps) {
                            DemonTagChip(
                                text = "${hud.fps} FPS",
                                accent = if (hud.fps >= 90) PlasmaCyan else EmberGold
                            )
                        }
                        IconButton(
                            onClick = onPause,
                            modifier = Modifier
                                .size(48.dp)
                                .padding(4.dp)
                                .clip(chamferedShape(10f))
                                .drawBehind {
                                    drawDemonFrame(accent = NeonCrimson, cutPx = 10f, fillAlpha = 0.9f)
                                }
                                .testTag("pause_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Pause,
                                contentDescription = stringResource(R.string.cd_pause),
                                tint = HudTextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    val leanLabel = when (hud.leanStage) {
                        1 -> "STRAIGHT"
                        2 -> "SLIGHT"
                        3 -> "DEEP LEAN"
                        else -> "KNEE-DOWN"
                    }
                    val leanCol = when (hud.leanStage) {
                        4 -> EmberGold
                        3 -> DemonGlow
                        else -> HudTextSecondary
                    }
                    DemonTagChip(text = leanLabel, accent = leanCol)
                }
            }
        }

        // Dynamic center event banner
        if (hud.banner != RaceBannerType.NONE && hud.bannerText.isNotEmpty()) {
            val bannerCol = when (hud.banner) {
                RaceBannerType.CHECKPOINT -> PlasmaCyan
                RaceBannerType.OVERDRIVE -> EmberGold
                RaceBannerType.WIPEOUT -> NeonCrimson
                RaceBannerType.NONE -> Color.Transparent
            }
            DemonPanelBox(
                accent = bannerCol,
                cutPx = 14f,
                showHorns = hud.banner == RaceBannerType.OVERDRIVE,
                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 6.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 86.dp)
            ) {
                Text(
                    text = hud.bannerText,
                    fontFamily = OrbitronFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = bannerCol,
                    letterSpacing = 2.sp
                )
            }
        }

        // Low-profile bottom telemetry dock positioned STRICTLY BELOW the rider's rear tire!
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(bottom = 3.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BoostBarCompact(
                title = stringResource(R.string.hud_demon_boost),
                status = if (hud.isNosActive) "ACTIVE!" else if (hud.nosMeter >= 0.3f) "READY" else "NITRO",
                value = hud.nosMeter,
                accent = if (hud.isNosActive) PlasmaCyan else NeonCrimson,
                pulse = pulse,
                isShield = false,
                modifier = Modifier.width(152.dp)
            )

            // Horned Concept-Art Speed Clock right below the rider!
            DemonSpeedClock(
                speedMph = hud.speedMph,
                useKmh = useKmh,
                rpmRatio = hud.rpmRatio,
                gear = hud.gear,
                isApex = hud.leanStage == 4,
                isNos = hud.isNosActive,
                modifier = Modifier.size(width = 136.dp, height = 78.dp)
            )

            BoostBarCompact(
                title = stringResource(R.string.hud_resonance),
                status = stringResource(R.string.hud_shield),
                value = hud.shieldMeter,
                accent = DemonGlow,
                pulse = pulse,
                isShield = true,
                modifier = Modifier.width(142.dp)
            )
        }

        // Sleek compact concept-art touch buttons
        TouchControlLayer(
            layout = layout,
            lightsOn = hud.lightsOn,
            nosReady = hud.nosMeter >= 0.25f,
            pressedButtons = pressedButtons,
            onButtonPressChange = onButtonPressChange,
            onToggleLights = onToggleLights
        )
    }
}

@Composable
private fun RacerProfileModule(
    riderName: String,
    position: Int,
    shield: Float,
    nos: Float
) {
    val ordinal = when (position) {
        1 -> "1st"
        2 -> "2nd"
        3 -> "3rd"
        else -> "${position}th"
    }
    DemonPanelBox(
        accent = NeonCrimson,
        cutPx = 14f,
        fillAlpha = 0.9f,
        showHorns = false,
        contentPadding = PaddingValues(horizontal = 7.dp, vertical = 5.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(chamferedShape(9f))
                    .drawBehind {
                        drawDemonFrame(accent = DemonGlow, cutPx = 9f, showCarbonLines = false)
                    }
                    .padding(2.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.rider_demon_portrait),
                    contentDescription = stringResource(R.string.cd_demon_rider_portrait),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(chamferedShape(7f))
                )
            }
            Spacer(Modifier.width(7.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = riderName,
                    fontFamily = OrbitronFontFamily,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = HudTextPrimary
                )
                MiniStatBar(label = "HP", value = shield, fill = NeonCrimson, modifier = Modifier.width(62.dp))
                MiniStatBar(label = "NRG", value = nos, fill = EmberGold, modifier = Modifier.width(62.dp))
                Text(
                    text = ordinal,
                    fontFamily = OrbitronFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = EmberGold
                )
            }
        }
    }
}

@Composable
private fun MiniStatBar(label: String, value: Float, fill: Color, modifier: Modifier = Modifier) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        Text(
            text = label,
            fontFamily = ChakraPetchFontFamily,
            fontSize = 7.sp,
            color = HudTextSecondary,
            modifier = Modifier.width(18.dp)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(4.5.dp)
                .clip(angledPlateShape(4f))
                .background(ObsidianVoid)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(value.coerceIn(0f, 1f))
                    .background(fill)
            )
        }
    }
}

@Composable
private fun TopTelemetryBar(
    highScore: Long,
    score: Long,
    timeRemaining: Float,
    stageCode: String,
    stageName: String,
    pulse: Float
) {
    val timeInt = timeRemaining.roundToInt().coerceAtLeast(0)
    val timeUrgent = timeRemaining < 10f
    val timeColor = if (timeUrgent) NeonCrimson.copy(alpha = pulse) else EmberGold

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        DemonPanelBox(
            accent = if (timeUrgent) NeonCrimson else DemonGlow,
            cutPx = 15f,
            fillAlpha = 0.92f,
            showHorns = false,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(horizontalAlignment = Alignment.Start) {
                    Text(
                        text = stringResource(R.string.hud_top),
                        fontFamily = ChakraPetchFontFamily,
                        fontSize = 7.5.sp,
                        color = DemonGlow,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = highScore.toString().padStart(7, '0'),
                        fontFamily = OrbitronFontFamily,
                        fontSize = 11.sp,
                        color = HudTextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.hud_time),
                        fontFamily = ChakraPetchFontFamily,
                        fontSize = 7.5.sp,
                        color = if (timeUrgent) NeonCrimson else HudTextSecondary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = timeInt.toString().padStart(2, '0'),
                        fontFamily = OrbitronFontFamily,
                        fontSize = 21.sp,
                        color = timeColor,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 21.sp
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = stringResource(R.string.hud_score),
                        fontFamily = ChakraPetchFontFamily,
                        fontSize = 7.5.sp,
                        color = PlasmaCyan,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = score.toString().padStart(7, '0'),
                        fontFamily = OrbitronFontFamily,
                        fontSize = 11.sp,
                        color = HudTextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = "$stageCode / $stageName",
            fontFamily = ChakraPetchFontFamily,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = DemonGlow,
            letterSpacing = 1.4.sp
        )
    }
}

@Composable
private fun StageProgressBar(
    progress: Float,
    checkpoints: List<Float>,
    modifier: Modifier = Modifier
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        Text(
            text = "S",
            fontFamily = OrbitronFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            color = EmberGold,
            modifier = Modifier.padding(end = 5.dp)
        )
        Canvas(modifier = Modifier.weight(1f).fillMaxHeight()) {
            val cy = size.height * 0.5f
            val barH = 6.5f
            val w = size.width

            drawRect(
                color = ObsidianVoid.copy(alpha = 0.88f),
                topLeft = Offset(0f, cy - barH * 0.5f),
                size = Size(w, barH)
            )
            drawRect(
                color = NeonCrimson.copy(alpha = 0.85f),
                topLeft = Offset(0f, cy - barH * 0.5f),
                size = Size(w, barH),
                style = Stroke(width = 1.5f)
            )
            val fillW = (w * progress.coerceIn(0f, 1f))
            if (fillW > 1f) {
                drawRect(
                    brush = Brush.horizontalGradient(listOf(NeonCrimson, EmberGold)),
                    topLeft = Offset(0f, cy - barH * 0.5f),
                    size = Size(fillW, barH)
                )
            }
            checkpoints.forEach { cp ->
                val cx = w * cp.coerceIn(0.02f, 0.98f)
                val passed = progress >= cp
                val dPath = Path().apply {
                    moveTo(cx, cy - 5.5f)
                    lineTo(cx + 4.5f, cy)
                    lineTo(cx, cy + 5.5f)
                    lineTo(cx - 4.5f, cy)
                    close()
                }
                drawPath(dPath, color = if (passed) PlasmaCyan else CarbonPanel)
                drawPath(dPath, color = Color.White, style = Stroke(1.2f))
            }
            val mx = fillW.coerceIn(6f, w - 6f)
            val marker = Path().apply {
                moveTo(mx - 5.5f, cy - 2f)
                lineTo(mx - 7.5f, cy - 8f)
                lineTo(mx - 2f, cy - 3.5f)
                lineTo(mx + 2f, cy - 3.5f)
                lineTo(mx + 7.5f, cy - 8f)
                lineTo(mx + 5.5f, cy - 2f)
                lineTo(mx, cy + 4.5f)
                close()
            }
            drawPath(marker, color = NeonCrimson)
            drawCircle(color = EmberGold, radius = 2.2f, center = Offset(mx, cy))
        }
        Text(
            text = "G",
            fontFamily = OrbitronFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            color = DemonGlow,
            modifier = Modifier.padding(start = 5.dp)
        )
    }
}

@Composable
private fun BoostBarCompact(
    title: String,
    status: String,
    value: Float,
    accent: Color,
    pulse: Float,
    isShield: Boolean,
    modifier: Modifier = Modifier
) {
    DemonPanelBox(
        accent = accent,
        cutPx = 10f,
        fillAlpha = 0.88f,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 5.dp),
        modifier = modifier
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DemonIconBadge(
                icon = if (isShield) Icons.Default.Shield else Icons.Default.LocalFireDepartment,
                accent = accent,
                size = 28.dp
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = title,
                        fontFamily = ChakraPetchFontFamily,
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Bold,
                        color = HudTextPrimary
                    )
                    Text(
                        text = status,
                        fontFamily = OrbitronFontFamily,
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (!isShield && value >= 0.3f) EmberGold.copy(alpha = pulse) else accent
                    )
                }
                SegmentedGaugeBar(
                    value = value,
                    activeBrush = Brush.horizontalGradient(
                        if (!isShield && accent == PlasmaCyan) listOf(PlasmaCyan, Color.White)
                        else listOf(accent, EmberGold)
                    ),
                    segments = 8,
                    modifier = Modifier.fillMaxWidth().height(7.5.dp)
                )
            }
        }
    }
}

@Composable
private fun SegmentedGaugeBar(
    value: Float,
    activeBrush: Brush,
    segments: Int,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        for (i in 0 until segments) {
            val threshold = (i + 0.5f) / segments.toFloat()
            val lit = value >= threshold
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(angledPlateShape(3f))
                    .background(if (lit) Color.Transparent else ObsidianVoid.copy(alpha = 0.88f))
                    .then(if (lit) Modifier.background(activeBrush) else Modifier)
            )
        }
    }
}

/**
 * Concept-art Speedometer & Tachometer Module modeled directly after the
 * "DEMON RIDER HUD & UI Asset Sheet" dial, tucked strictly BELOW the rider.
 */
@Composable
private fun DemonSpeedClock(
    speedMph: Float,
    useKmh: Boolean,
    rpmRatio: Float,
    gear: Int,
    isApex: Boolean,
    isNos: Boolean,
    modifier: Modifier = Modifier
) {
    val displaySpeed = if (useKmh) (speedMph * 1.60934f).roundToInt() else speedMph.roundToInt()
    val unitLabel = if (useKmh) "KM/H" else "MPH"
    val borderAccent = if (isNos) PlasmaCyan else NeonCrimson

    Box(
        modifier = modifier
            .drawBehind {
                val w = size.width
                val h = size.height
                val cx = w * 0.5f
                val cy = h * 0.54f
                val outerR = h * 0.50f
                val dpScale = density

                // Outer angular carbon wings cradling the round clock bezel
                val housing = Path().apply {
                    moveTo(cx - w * 0.44f, cy - h * 0.14f)
                    lineTo(cx - outerR * 0.85f, h * 0.10f)
                    lineTo(cx + outerR * 0.85f, h * 0.10f)
                    lineTo(cx + w * 0.44f, cy - h * 0.14f)
                    lineTo(cx + w * 0.48f, h * 0.82f)
                    lineTo(cx + w * 0.30f, h)
                    lineTo(cx - w * 0.30f, h)
                    lineTo(cx - w * 0.48f, h * 0.82f)
                    close()
                }
                drawPath(
                    path = housing,
                    brush = Brush.verticalGradient(listOf(Color(0xFF281D24), Color(0xFF0E0A11), Color(0xFF1A1016)))
                )
                drawPath(housing, color = Color(0xFF564B54), style = Stroke(width = 1.4f * dpScale))
                drawPath(housing, color = borderAccent.copy(alpha = 0.72f), style = Stroke(width = 0.8f * dpScale))

                // Fierce twin curved demon horns crowning the dial shoulders (concept sheet signature!)
                for (side in listOf(-1f, 1f)) {
                    val horn = Path().apply {
                        moveTo(cx + side * outerR * 0.62f, cy - outerR * 0.56f)
                        quadraticTo(
                            cx + side * outerR * 1.18f, cy - outerR * 0.85f,
                            cx + side * outerR * 0.90f, -h * 0.08f
                        )
                        quadraticTo(
                            cx + side * outerR * 0.76f, cy - outerR * 0.70f,
                            cx + side * outerR * 0.44f, cy - outerR * 0.74f
                        )
                        close()
                    }
                    drawPath(
                        path = horn,
                        brush = Brush.verticalGradient(listOf(Color(0xFFFF6D7A), borderAccent, Color(0xFF4D0812)))
                    )
                    drawPath(horn, color = Color(0xFFFFE5E8).copy(alpha = 0.7f), style = Stroke(0.55f * dpScale))
                }

                // Side curved wing gauges (Left = throttle/grip, Right = heat/MAX)
                val sideR = outerR * 1.32f
                drawArc(
                    color = Color(0xFF31242B),
                    startAngle = 152f,
                    sweepAngle = 56f,
                    useCenter = false,
                    topLeft = Offset(cx - sideR, cy - sideR),
                    size = Size(sideR * 2f, sideR * 2f),
                    style = Stroke(width = 2.8f * dpScale, cap = StrokeCap.Round)
                )
                drawArc(
                    brush = Brush.verticalGradient(listOf(EmberGold, NeonCrimson)),
                    startAngle = 152f,
                    sweepAngle = 56f * rpmRatio.coerceIn(0f, 1f),
                    useCenter = false,
                    topLeft = Offset(cx - sideR, cy - sideR),
                    size = Size(sideR * 2f, sideR * 2f),
                    style = Stroke(width = 2.5f * dpScale, cap = StrokeCap.Round)
                )
                drawArc(
                    color = Color(0xFF31242B),
                    startAngle = -28f,
                    sweepAngle = 56f,
                    useCenter = false,
                    topLeft = Offset(cx - sideR, cy - sideR),
                    size = Size(sideR * 2f, sideR * 2f),
                    style = Stroke(width = 2.8f * dpScale, cap = StrokeCap.Round)
                )
                drawArc(
                    brush = Brush.verticalGradient(listOf(if (isNos) PlasmaCyan else Color(0xFFFF2438), EmberGold)),
                    startAngle = 28f - (56f * rpmRatio.coerceIn(0f, 1f)),
                    sweepAngle = 56f * rpmRatio.coerceIn(0f, 1f),
                    useCenter = false,
                    topLeft = Offset(cx - sideR, cy - sideR),
                    size = Size(sideR * 2f, sideR * 2f),
                    style = Stroke(width = 2.5f * dpScale, cap = StrokeCap.Round)
                )

                // Inner circular dial face
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF28121B), Color(0xFF0E0910)),
                        center = Offset(cx, cy),
                        radius = outerR
                    ),
                    radius = outerR,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = borderAccent.copy(alpha = 0.85f),
                    radius = outerR,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.3f * dpScale)
                )

                // Main RPM sweep track & fiery active arc
                val startAngle = 148f
                val sweepTotal = 244f
                val arcR = outerR - 3.2f * dpScale
                drawArc(
                    color = Color(0xFF2B1D24),
                    startAngle = startAngle,
                    sweepAngle = sweepTotal,
                    useCenter = false,
                    topLeft = Offset(cx - arcR, cy - arcR),
                    size = Size(arcR * 2f, arcR * 2f),
                    style = Stroke(width = 3.2f * dpScale, cap = StrokeCap.Round)
                )
                val filledSweep = sweepTotal * rpmRatio.coerceIn(0f, 1f)
                drawArc(
                    brush = Brush.horizontalGradient(
                        listOf(EmberGold, Color(0xFFFF6D1A), borderAccent)
                    ),
                    startAngle = startAngle,
                    sweepAngle = filledSweep,
                    useCenter = false,
                    topLeft = Offset(cx - arcR, cy - arcR),
                    size = Size(arcR * 2f, arcR * 2f),
                    style = Stroke(width = 2.8f * dpScale, cap = StrokeCap.Round)
                )

                // Detailed tachometer tick marks around the dial
                for (t in 0..10) {
                    val ang = ((startAngle + (sweepTotal * t / 10f)) * PI / 180.0)
                    val rIn = arcR - (if (t % 2 == 0) 5.2f else 3.4f) * dpScale
                    val rOut = arcR - 1.0f * dpScale
                    drawLine(
                        color = if (t >= 8) NeonCrimson else Color.White.copy(alpha = 0.72f),
                        start = Offset(cx + cos(ang).toFloat() * rIn, cy + sin(ang).toFloat() * rIn),
                        end = Offset(cx + cos(ang).toFloat() * rOut, cy + sin(ang).toFloat() * rOut),
                        strokeWidth = (if (t % 2 == 0) 1.2f else 0.7f) * dpScale
                    )
                }

                // Glowing red tachometer needle
                val needleAng = ((startAngle + filledSweep) * PI / 180.0)
                drawLine(
                    color = if (isNos) PlasmaCyan else Color(0xFFFF3040),
                    start = Offset(cx, cy),
                    end = Offset(
                        cx + cos(needleAng).toFloat() * (arcR - 1.5f * dpScale),
                        cy + sin(needleAng).toFloat() * (arcR - 1.5f * dpScale)
                    ),
                    strokeWidth = 1.6f * dpScale,
                    cap = StrokeCap.Round
                )

                // Bottom octagonal GEAR badge plate (density-scaled to snugly frame G{gear})
                val podW = 34f * dpScale
                val podH = 16f * dpScale
                val podTop = h - podH + 1f * dpScale
                val podBottom = h + 1f * dpScale
                val pod = Path().apply {
                    moveTo(cx - podW * 0.42f, podTop)
                    lineTo(cx + podW * 0.42f, podTop)
                    lineTo(cx + podW * 0.56f, podTop + podH * 0.40f)
                    lineTo(cx + podW * 0.42f, podBottom)
                    lineTo(cx - podW * 0.42f, podBottom)
                    lineTo(cx - podW * 0.56f, podTop + podH * 0.40f)
                    close()
                }
                drawPath(pod, color = Color(0xFF140D13))
                drawPath(pod, color = borderAccent, style = Stroke(width = 1.1f * dpScale))
            },
        contentAlignment = Alignment.Center
    ) {
        // Side mini wing labels (matching concept sheet APEX / MAX markers)
        Text(
            text = if (isApex) "APEX" else "-",
            fontFamily = OrbitronFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 6.5.sp,
            color = if (isApex) EmberGold else HudTextSecondary,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 10.dp, bottom = 10.dp)
        )
        Text(
            text = if (isNos) "MAX" else "+",
            fontFamily = OrbitronFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 6.5.sp,
            color = if (isNos) PlasmaCyan else DemonGlow,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 10.dp, bottom = 10.dp)
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 10.dp)
        ) {
            Text(
                text = "RPM x1000",
                fontFamily = ChakraPetchFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 5.5.sp,
                color = HudTextSecondary,
                letterSpacing = 0.6.sp
            )
            Text(
                text = displaySpeed.toString(),
                fontFamily = OrbitronFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 23.sp,
                color = if (isNos) PlasmaCyan else Color(0xFFFFF4E6),
                lineHeight = 21.sp
            )
            Text(
                text = unitLabel,
                fontFamily = ChakraPetchFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 6.5.sp,
                color = DemonGlow,
                letterSpacing = 1.sp
            )
        }

        // Gear badge centered squarely inside the bottom octagonal pod
        Text(
            text = "G$gear",
            fontFamily = OrbitronFontFamily,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Bold,
            color = EmberGold,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 1.dp)
        )
    }
}

@Composable
private fun TouchControlLayer(
    layout: ControlLayoutConfig,
    lightsOn: Boolean,
    nosReady: Boolean,
    pressedButtons: Set<ControlButtonId>,
    onButtonPressChange: (ControlButtonId, Boolean) -> Unit,
    onToggleLights: () -> Unit
) {
    val density = LocalDensity.current
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val fullW = with(density) { maxWidth.toPx() }
        val fullH = with(density) { maxHeight.toPx() }

        layout.buttons.values.forEach { cfg ->
            if (!cfg.visible) return@forEach
            val bwPx = cfg.w * fullW
            val bhPx = cfg.h * fullH
            val leftPx = (cfg.x * fullW - bwPx * 0.5f).roundToInt()
            val topPx = (cfg.y * fullH - bhPx * 0.5f).roundToInt()
            val isPressed = cfg.id in pressedButtons
            val combinedAlpha = (cfg.opacity * layout.globalOpacity).coerceIn(0.22f, 1f)

            val accent = when (cfg.id) {
                ControlButtonId.NOS -> if (nosReady) PlasmaCyan else HudTextSecondary
                ControlButtonId.THROTTLE -> NeonCrimson
                ControlButtonId.DRIFT -> EmberGold
                ControlButtonId.BRAKE -> Color(0xFFFF6D5E)
                ControlButtonId.LIGHTS -> if (lightsOn) EmberGold else HudTextSecondary
                else -> DemonGlow
            }

            Box(
                modifier = Modifier
                    .offset { IntOffset(leftPx, topPx) }
                    .size(
                        width = with(density) { bwPx.toDp() }.coerceAtLeast(48.dp),
                        height = with(density) { bhPx.toDp() }.coerceAtLeast(48.dp)
                    )
                    .alpha(if (isPressed) 1f else combinedAlpha)
                    .clip(chamferedShape(12f))
                    .drawBehind {
                        drawDemonFrame(
                            accent = if (isPressed) Color.White else accent,
                            cutPx = 12f,
                            fillAlpha = if (isPressed) 0.94f else 0.72f,
                            showCarbonLines = true,
                            glowStrength = if (isPressed) 1.7f else 0.9f
                        )
                        if (isPressed) {
                            drawRect(color = accent.copy(alpha = 0.35f))
                        }
                    }
                    .pointerInput(cfg.id) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            if (cfg.id == ControlButtonId.LIGHTS) {
                                onToggleLights()
                                waitForUpOrCancellation()
                            } else {
                                onButtonPressChange(cfg.id, true)
                                waitForUpOrCancellation()
                                onButtonPressChange(cfg.id, false)
                            }
                        }
                    }
                    .testTag("ctrl_${cfg.id.name.lowercase()}"),
                contentAlignment = Alignment.Center
            ) {
                ControlButtonVisual(id = cfg.id, accent = if (isPressed) Color.White else accent)
            }
        }
    }
}

@Composable
private fun ControlButtonVisual(id: ControlButtonId, accent: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        val icon = when (id) {
            ControlButtonId.LEFT -> Icons.AutoMirrored.Filled.KeyboardArrowLeft
            ControlButtonId.RIGHT -> Icons.AutoMirrored.Filled.KeyboardArrowRight
            ControlButtonId.THROTTLE -> Icons.Default.Speed
            ControlButtonId.BRAKE -> Icons.Default.Warning
            ControlButtonId.DRIFT -> Icons.Default.LocalFireDepartment
            ControlButtonId.NOS -> Icons.Default.Bolt
            ControlButtonId.LIGHTS -> Icons.Default.Highlight
        }
        Icon(
            imageVector = icon,
            contentDescription = id.defaultLabel,
            tint = accent,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = id.defaultLabel,
            fontFamily = OrbitronFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 7.sp,
            color = accent
        )
    }
}
