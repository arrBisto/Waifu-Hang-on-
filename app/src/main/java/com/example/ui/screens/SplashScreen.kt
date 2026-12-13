package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.DemonPanelBox
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.DemonGlow
import com.example.ui.theme.EmberGold
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OrbitronFontFamily
import kotlin.math.sin
import kotlin.random.Random

/**
 * Animated Volcanic Flame Splash Screen for WAIFU HANG-ON.
 * Displays the clean text-free Demon Rider + Apex-07 artwork with live animated
 * flames behind the WAIFU HANG-ON logo, rising embers, lightning flickers,
 * and a pulsing "TAP ANYWHERE TO START" prompt that loads the Main UI.
 */
@Composable
fun SplashScreen(
    onTapToContinue: () -> Unit
) {
    val inf = rememberInfiniteTransition(label = "splash_anim")

    // Continuous time phase driving flame tongues, embers, and lightning
    val timePhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 6.2831855f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "flame_time"
    )
    // Slow cinematic Ken Burns breathing zoom
    val bgZoom by inf.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.055f,
        animationSpec = infiniteRepeatable(tween(6500), RepeatMode.Reverse),
        label = "zoom"
    )
    // Tap prompt pulse
    val tapPulse by inf.animateFloat(
        initialValue = 0.42f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(780), RepeatMode.Reverse),
        label = "tap_pulse"
    )
    val logoGlow by inf.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(920), RepeatMode.Reverse),
        label = "logo_glow"
    )

    val embers = remember {
        List(28) {
            Triple(Random.nextFloat(), Random.nextFloat(), 2.2f + Random.nextFloat() * 4.0f)
        }
    }

    val interaction = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .clickable(interactionSource = interaction, indication = null, onClick = onTapToContinue)
            .testTag("splash_tap_area")
    ) {
        // 1. Clean volcanic Apex-07 artwork (zero baked-in "DEMON RIDER" logo!)
        Image(
            painter = painterResource(R.drawable.title_bg),
            contentDescription = stringResource(R.string.cd_stage_preview),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .scale(bgZoom)
        )

        // Subtle atmospheric darkening on left so the fiery logo pops sharply
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to ObsidianVoid.copy(alpha = 0.62f),
                        0.50f to ObsidianVoid.copy(alpha = 0.25f),
                        0.75f to Color.Transparent,
                        1.0f to ObsidianVoid.copy(alpha = 0.28f)
                    )
                )
        )

        // 2. Live animated roaring flame tongues behind the WAIFU HANG-ON logo + bottom magma glow + embers
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Bottom volcanic heat glow along the road edge only (kept well below the logo text!)
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color(0x38FF3A00), Color(0x70FF5E00)),
                    startY = h * 0.78f,
                    endY = h
                ),
                size = size
            )

            // Swirling foreground volcanic embers (subtle, never obscuring the logo)
            embers.forEachIndexed { idx, (bx, by, rad) ->
                val normT = (timePhase / 6.2831855f)
                val y = ((by - normT * (0.65f + (idx % 3) * 0.2f)) % 1f + 1f) % 1f
                val x = bx + sin(timePhase * 1.2 + idx * 0.7).toFloat() * 0.03f
                val col = when (idx % 3) {
                    0 -> Color(0xFFFF4500)
                    1 -> Color(0xFFFFAE00)
                    else -> Color(0xFFFFE57F)
                }
                drawCircle(
                    color = col.copy(alpha = (1f - y * 0.8f) * 0.72f),
                    radius = rad * 0.85f,
                    center = Offset(x * w, y * h)
                )
            }

            // Subtle lightning flash accent in upper-left storm sky
            if (sin(timePhase * 4.0) > 0.92f) {
                val lx = w * 0.22f
                drawLine(
                    color = Color(0xFFFFD8A6).copy(alpha = 0.7f),
                    start = Offset(lx, 0f),
                    end = Offset(lx + 24f, h * 0.16f),
                    strokeWidth = 3.5f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color(0xFFFFD8A6).copy(alpha = 0.5f),
                    start = Offset(lx + 24f, h * 0.16f),
                    end = Offset(lx - 12f, h * 0.30f),
                    strokeWidth = 2.2f,
                    cap = StrokeCap.Round
                )
            }
        }

        // 3. Fiery Animated "WAIFU HANG-ON" Emblem + Demon Horns + "TAP TO START"
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 28.dp, vertical = 20.dp)
        ) {
            Column(
                modifier = Modifier.align(Alignment.CenterStart),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Demon horn emblem crest crowning the logo
                Canvas(
                    modifier = Modifier
                        .width(220.dp)
                        .height(34.dp)
                ) {
                    val w = size.width
                    val h = size.height
                    for (side in listOf(-1f, 1f)) {
                        val horn = Path().apply {
                            moveTo(w * 0.5f + side * 72f, h)
                            quadraticTo(w * 0.5f + side * 110f, h * 0.35f, w * 0.5f + side * 88f, 0f)
                            quadraticTo(w * 0.5f + side * 78f, h * 0.5f, w * 0.5f + side * 46f, h)
                            close()
                        }
                        drawPath(
                            path = horn,
                            brush = Brush.verticalGradient(listOf(EmberGold, NeonCrimson, Color(0xFF5A0611)))
                        )
                        drawPath(horn, color = Color(0xFFFFE5E8).copy(alpha = 0.7f), style = Stroke(1.4f))
                    }
                    // Center glowing diamond slash
                    drawLine(
                        brush = Brush.horizontalGradient(listOf(Color.Transparent, EmberGold, NeonCrimson, EmberGold, Color.Transparent)),
                        start = Offset(10f, h - 3f),
                        end = Offset(w - 10f, h - 3f),
                        strokeWidth = 3f
                    )
                }

                Text(
                    text = "WAIFU",
                    style = TextStyle(
                        fontFamily = OrbitronFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontStyle = FontStyle.Italic,
                        fontSize = 54.sp,
                        letterSpacing = 4.sp,
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0xFFFFF8E8), EmberGold, NeonCrimson, Color(0xFF8C0D1D))
                        ),
                        shadow = Shadow(
                            color = NeonCrimson.copy(alpha = logoGlow),
                            offset = Offset(0f, 0f),
                            blurRadius = 10f
                        )
                    )
                )

                Text(
                    text = "HANG-ON",
                    style = TextStyle(
                        fontFamily = OrbitronFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontStyle = FontStyle.Italic,
                        fontSize = 44.sp,
                        letterSpacing = 3.sp,
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.White, Color(0xFFFFC9A0), Color(0xFFFF3820), Color(0xFF6B0915))
                        ),
                        shadow = Shadow(
                            color = Color(0xFFFF5E00).copy(alpha = logoGlow),
                            offset = Offset(0f, 2f),
                            blurRadius = 9f
                        )
                    ),
                    modifier = Modifier.padding(top = 0.dp)
                )

                Spacer(Modifier.height(6.dp))

                Text(
                    text = "APEX-07 DEMON  •  ARCADE RACING",
                    fontFamily = ChakraPetchFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = Color(0xFFFFD8A6),
                    letterSpacing = 2.6.sp
                )

                Spacer(Modifier.height(26.dp))

                // Glowing Demon-framed "TAP TO START" badge
                DemonPanelBox(
                    accent = if (tapPulse > 0.72f) EmberGold else NeonCrimson,
                    cutPx = 14f,
                    fillAlpha = 0.85f,
                    showHorns = true,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 28.dp, vertical = 10.dp),
                    modifier = Modifier.alpha(0.62f + tapPulse * 0.38f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "TAP SCREEN TO START",
                            fontFamily = OrbitronFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color.White,
                            letterSpacing = 2.sp
                        )
                    }
                }
            }

            // Bottom subtle version badge
            Text(
                text = "120HZ EDITION",
                fontFamily = OrbitronFontFamily,
                fontSize = 9.sp,
                color = DemonGlow.copy(alpha = 0.75f),
                letterSpacing = 1.6.sp,
                modifier = Modifier.align(Alignment.BottomEnd)
            )
        }
    }
}
