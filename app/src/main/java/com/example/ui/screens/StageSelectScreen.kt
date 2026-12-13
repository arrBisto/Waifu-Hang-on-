package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.GarageState
import com.example.data.StageSpec
import com.example.ui.components.DemonButton
import com.example.ui.components.DemonPanelBox
import com.example.ui.components.chamferedShape
import com.example.ui.components.drawDemonFrame
import com.example.ui.theme.CarbonPanel
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.EmberGold
import com.example.ui.theme.HudTextPrimary
import com.example.ui.theme.HudTextSecondary
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.PlasmaCyan
import com.example.ui.theme.parseHexColor

@Composable
fun StageSelectScreen(
    stages: List<StageSpec>,
    garage: GarageState,
    onSelectStage: (StageSpec) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(ObsidianVoid, Color(0xFF170B16), ObsidianVoid))
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(vertical = 12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.btn_back),
                            tint = HudTextPrimary
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Column {
                        Text(
                            text = "SELECT CIRCUIT",
                            fontFamily = OrbitronFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = HudTextPrimary
                        )
                        Text(
                            text = "4 COLOR-GRADED STAGES  •  CHECKPOINT ATTACK",
                            fontFamily = ChakraPetchFontFamily,
                            fontSize = 10.sp,
                            color = NeonCrimson,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.4.sp
                        )
                    }
                }
                DemonPanelBox(
                    accent = EmberGold,
                    cutPx = 10f,
                    showCarbonLines = false,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "CR %,d".format(garage.credits),
                        fontFamily = OrbitronFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = EmberGold
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Horizontal stage cards
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(stages, key = { it.id }) { stage ->
                    val accent = parseHexColor(stage.primaryHex)
                    val cleared = stage.id in garage.clearedStages
                    val best = garage.bestTimesSec[stage.id]

                    StageCard(
                        stage = stage,
                        accent = accent,
                        cleared = cleared,
                        bestTimeSec = best,
                        onLaunch = { onSelectStage(stage) }
                    )
                }
            }
        }
    }
}

@Composable
private fun StageCard(
    stage: StageSpec,
    accent: Color,
    cleared: Boolean,
    bestTimeSec: Float?,
    onLaunch: () -> Unit
) {
    val previewRes = when (stage.theme) {
        "CYBER" -> R.drawable.bg_neon_cyber
        "CHERRY" -> R.drawable.bg_cherry_coast
        "DEMON" -> R.drawable.title_bg
        else -> null
    }

    Column(
        modifier = Modifier
            .width(280.dp)
            .fillMaxHeight()
            .clip(chamferedShape(18f))
            .drawBehind {
                drawDemonFrame(accent = accent, cutPx = 18f, fillAlpha = 0.94f, showCarbonLines = true)
            }
            .padding(3.dp)
            .clickable(onClick = onLaunch)
            .testTag("stage_card_${stage.id}")
    ) {
        // Artwork header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.52f)
                .background(
                    Brush.verticalGradient(listOf(parseHexColor(stage.skyTopHex), parseHexColor(stage.skyBottomHex)))
                )
        ) {
            if (previewRes != null) {
                Image(
                    painter = painterResource(previewRes),
                    contentDescription = stage.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                // Mystic Forest glowing emerald backdrop
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                listOf(accent.copy(alpha = 0.55f), Color(0xFF0A241A), Color(0xFF06110D))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "MYSTIC\nSHRINE",
                        fontFamily = OrbitronFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = Color(0xFFFFF2B2)
                    )
                }
            }

            // Corner badges
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(chamferedShape(8f))
                        .background(ObsidianVoid.copy(alpha = 0.85f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (stage.night) Icons.Default.NightlightRound else Icons.Default.WbSunny,
                            contentDescription = null,
                            tint = if (stage.night) PlasmaCyan else EmberGold,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (stage.night) "NIGHT" else "SUNSET",
                            fontFamily = ChakraPetchFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                            color = HudTextPrimary
                        )
                    }
                }
                if (cleared) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Cleared",
                        tint = PlasmaCyan,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // Info body
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.48f)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = stage.code,
                    fontFamily = ChakraPetchFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = accent,
                    letterSpacing = 1.6.sp
                )
                Text(
                    text = stage.name,
                    fontFamily = OrbitronFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = HudTextPrimary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stage.description,
                    fontFamily = ChakraPetchFontFamily,
                    fontSize = 11.sp,
                    color = HudTextSecondary,
                    maxLines = 2
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (bestTimeSec != null) "BEST %.1fs".format(bestTimeSec) else "TIME ${stage.timeLimit}s",
                        fontFamily = OrbitronFontFamily,
                        fontSize = 10.sp,
                        color = HudTextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "REWARD +%,d CR".format(stage.rewardCredits),
                        fontFamily = ChakraPetchFontFamily,
                        fontSize = 10.sp,
                        color = EmberGold,
                        fontWeight = FontWeight.Bold
                    )
                }
                DemonButton(
                    label = "RACE",
                    icon = Icons.Default.PlayArrow,
                    accent = accent,
                    primary = true,
                    cutPx = 10f,
                    fontSize = 10.sp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    onClick = onLaunch
                )
            }
        }
    }
}
