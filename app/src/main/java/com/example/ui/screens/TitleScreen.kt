package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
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
import com.example.ui.components.DemonButton
import com.example.ui.components.DemonPanelBox
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.DemonGlow
import com.example.ui.theme.EmberGold
import com.example.ui.theme.HudTextPrimary
import com.example.ui.theme.HudTextSecondary
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OrbitronFontFamily
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun TitleScreen(
    credits: Int,
    highScore: Long,
    onPlayClick: () -> Unit,
    onGarageClick: () -> Unit,
    onControlsClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    val inf = rememberInfiniteTransition(label = "title_anim")
    val pulse by inf.animateFloat(
        initialValue = 0.97f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(tween(950), RepeatMode.Reverse),
        label = "pulse"
    )
    val emberPhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4200), RepeatMode.Restart),
        label = "embers"
    )

    val embers = remember {
        List(24) { Triple(Random.nextFloat(), Random.nextFloat(), 2.2f + Random.nextFloat() * 3.8f) }
    }

    Box(modifier = Modifier.fillMaxSize().background(ObsidianVoid)) {
        // Clean volcanic Apex-07 artwork (zero baked-in Demon Rider text!)
        Image(
            painter = painterResource(R.drawable.title_bg),
            contentDescription = stringResource(R.string.cd_stage_preview),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to ObsidianVoid.copy(alpha = 0.85f),
                        0.46f to ObsidianVoid.copy(alpha = 0.52f),
                        0.72f to Color.Transparent,
                        1.0f to ObsidianVoid.copy(alpha = 0.30f)
                    )
                )
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            embers.forEachIndexed { idx, (bx, by, rad) ->
                val y = ((by - emberPhase + idx * 0.03f) % 1f + 1f) % 1f
                val x = bx + sin((emberPhase * 6.28f + idx).toDouble()).toFloat() * 0.025f
                val col = if (idx % 2 == 0) Color(0xFFFF7A24) else Color(0xFFFFD15C)
                drawCircle(
                    color = col.copy(alpha = (1f - y) * 0.72f),
                    radius = rad,
                    center = Offset(x * size.width, y * size.height)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 22.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar using concept-art DemonPanelBox borders
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DemonPanelBox(
                    accent = NeonCrimson,
                    cutPx = 12f,
                    fillAlpha = 0.88f,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "APEX-07 // WAIFU HANG-ON",
                        fontFamily = OrbitronFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = DemonGlow,
                        letterSpacing = 1.4.sp
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatBadge(label = "BEST", value = highScore.toString().padStart(7, '0'), accent = HudTextPrimary)
                    StatBadge(label = "CR", value = "%,d".format(credits), accent = EmberGold)
                }
            }

            // Main menu deck with concept-art metallic carbon + glowing red buttons
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                Text(
                    text = "WAIFU HANG-ON",
                    style = TextStyle(
                        fontFamily = OrbitronFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontStyle = FontStyle.Italic,
                        fontSize = 34.sp,
                        letterSpacing = 2.sp,
                        brush = Brush.verticalGradient(listOf(Color.White, EmberGold, NeonCrimson)),
                        shadow = Shadow(color = NeonCrimson, offset = Offset.Zero, blurRadius = 18f)
                    )
                )
                Text(
                    text = "APEX-07 DEMON  •  MAIN MENU",
                    fontFamily = ChakraPetchFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = EmberGold,
                    letterSpacing = 2.sp
                )

                Spacer(Modifier.height(4.dp))

                DemonButton(
                    label = "SELECT CIRCUIT",
                    icon = Icons.Default.PlayArrow,
                    accent = NeonCrimson,
                    primary = true,
                    cutPx = 16f,
                    fontSize = 15.sp,
                    contentPadding = PaddingValues(horizontal = 32.dp, vertical = 13.dp),
                    onClick = onPlayClick,
                    modifier = Modifier
                        .scale(pulse)
                        .testTag("title_play_button")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DemonButton(
                        label = stringResource(R.string.title_garage),
                        icon = Icons.Default.Build,
                        accent = EmberGold,
                        cutPx = 12f,
                        fontSize = 10.sp,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        onClick = onGarageClick,
                        modifier = Modifier.testTag("title_garage_button")
                    )
                    DemonButton(
                        label = "CONTROLS",
                        icon = Icons.Default.Tune,
                        accent = DemonGlow,
                        cutPx = 12f,
                        fontSize = 10.sp,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        onClick = onControlsClick,
                        modifier = Modifier.testTag("title_controls_button")
                    )
                    DemonButton(
                        label = stringResource(R.string.title_settings),
                        icon = Icons.Default.Settings,
                        accent = HudTextPrimary,
                        cutPx = 12f,
                        fontSize = 10.sp,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        onClick = onSettingsClick,
                        modifier = Modifier.testTag("title_settings_button")
                    )
                }
            }
        }
    }
}

@Composable
private fun StatBadge(label: String, value: String, accent: Color) {
    DemonPanelBox(
        accent = accent,
        cutPx = 10f,
        fillAlpha = 0.88f,
        showCarbonLines = false,
        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 5.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "$label ",
                fontFamily = ChakraPetchFontFamily,
                fontSize = 9.sp,
                color = HudTextSecondary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = value,
                fontFamily = OrbitronFontFamily,
                fontSize = 11.sp,
                color = accent,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
