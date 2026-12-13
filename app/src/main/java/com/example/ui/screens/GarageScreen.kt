package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import com.example.data.BikeComputedStats
import com.example.data.BikeSpec
import com.example.data.GarageState
import com.example.data.PartSpec
import com.example.data.RiderSpec
import com.example.data.UpgradeTrack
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
import com.example.ui.theme.UnderglowPalette
import com.example.ui.theme.parseHexColor

private enum class GarageTab(val label: String) {
    UPGRADES("UPGRADES"),
    BIKES("BIKES"),
    RIDERS("RIDERS"),
    PARTS("PARTS")
}

@Composable
fun GarageScreen(
    garage: GarageState,
    stats: BikeComputedStats,
    bikes: List<BikeSpec>,
    riders: List<RiderSpec>,
    parts: List<PartSpec>,
    upgrades: List<UpgradeTrack>,
    useKmh: Boolean,
    onUpgrade: (UpgradeTrack) -> Unit,
    onSelectUnderglow: (Long) -> Unit,
    onBuyOrEquipBike: (BikeSpec) -> Unit,
    onBuyOrEquipRider: (RiderSpec) -> Unit,
    onBuyOrEquipPart: (PartSpec) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    var tab by remember { mutableStateOf(GarageTab.UPGRADES) }
    val glowColor = Color(garage.underglowHex)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(ObsidianVoid, Color(0xFF1A0C16), ObsidianVoid))
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.btn_back), tint = HudTextPrimary)
                    }
                    Column {
                        Text(
                            text = "APEX-07 GARAGE",
                            fontFamily = OrbitronFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = HudTextPrimary
                        )
                        Text(
                            text = "TUNING  •  RIDERS  •  NEON LIGHTING",
                            fontFamily = ChakraPetchFontFamily,
                            fontSize = 9.sp,
                            color = DemonGlow,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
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

            Spacer(Modifier.height(8.dp))

            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                // LEFT SHOWCASE: Bike side profile + Rider full body + live neon underglow + computed stats
                Column(
                    modifier = Modifier
                        .weight(0.46f)
                        .fillMaxHeight()
                        .clip(chamferedShape(16f))
                        .drawBehind {
                            drawDemonFrame(accent = glowColor, cutPx = 16f, fillAlpha = 0.94f, showHorns = false)
                        }
                        .padding(12.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Bike + Rider spotlight stage
                    Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        // Live customizable underglow ellipse on garage floor
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawOval(
                                brush = Brush.radialGradient(
                                    colors = listOf(glowColor.copy(alpha = 0.65f), Color.Transparent),
                                    center = Offset(size.width * 0.43f, size.height * 0.80f),
                                    radius = size.width * 0.46f
                                ),
                                topLeft = Offset(size.width * 0.04f, size.height * 0.64f),
                                size = Size(size.width * 0.78f, size.height * 0.30f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Image(
                                painter = painterResource(R.drawable.bike_apex07_side),
                                contentDescription = stringResource(R.string.cd_bike_preview),
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .weight(0.70f)
                                    .fillMaxHeight(0.88f)
                            )
                            Image(
                                painter = painterResource(R.drawable.rider_demon_full),
                                contentDescription = stringResource(R.string.cd_rider_preview),
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .weight(0.30f)
                                    .fillMaxHeight(0.95f)
                            )
                        }
                    }

                    // Underglow color swatch picker
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "UNDERGLOW",
                            fontFamily = ChakraPetchFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = HudTextSecondary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            UnderglowPalette.forEach { (hex, _) ->
                                val selected = garage.underglowHex == hex
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(Color(hex))
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) Color.White else Color.Transparent,
                                            shape = CircleShape
                                        )
                                        .clickable { onSelectUnderglow(hex) }
                                )
                            }
                        }
                    }

                    // Computed live bike stats
                    val speedDisp = if (useKmh) "${(stats.topSpeedMph * 1.60934f).toInt()} KM/H" else "${stats.topSpeedMph.toInt()} MPH"
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        GarageStatRow("TOP SPEED", speedDisp, (stats.topSpeedMph / 290f).coerceIn(0f, 1f), NeonCrimson)
                        GarageStatRow("ACCEL", "${(stats.acceleration * 100).toInt()}%", (stats.acceleration / 1.7f).coerceIn(0f, 1f), EmberGold)
                        GarageStatRow("GRIP", "${(stats.grip * 100).toInt()}%", (stats.grip / 1.85f).coerceIn(0f, 1f), PlasmaCyan)
                        GarageStatRow("NOS POWER", "${(stats.nosPower * 100).toInt()}%", (stats.nosPower / 1.85f).coerceIn(0f, 1f), Color(0xFFFF68B4))
                    }
                }

                // RIGHT PANEL: Tabs + scrollable list
                Column(modifier = Modifier.weight(0.54f).fillMaxHeight()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        GarageTab.entries.forEach { t ->
                            val selected = tab == t
                            DemonButton(
                                label = t.label,
                                accent = if (selected) NeonCrimson else CarbonBorder,
                                primary = selected,
                                cutPx = 9f,
                                fontSize = 9.sp,
                                contentPadding = PaddingValues(vertical = 8.dp),
                                onClick = { tab = t },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("garage_tab_${t.name.lowercase()}")
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        when (tab) {
                            GarageTab.UPGRADES -> {
                                items(upgrades, key = { it.id }) { track ->
                                    val lv = garage.upgradeLevels[track.id] ?: 0
                                    val maxed = lv >= track.maxLevel
                                    val cost = track.costForNext(lv)
                                    val canAfford = garage.credits >= cost && !maxed
                                    GarageActionCard(
                                        title = "${track.name}  LV.$lv/${track.maxLevel}",
                                        subtitle = track.description,
                                        accent = if (track.id == "lighting") glowColor else DemonGlow,
                                        buttonText = if (maxed) "MAXED" else "%,d CR".format(cost),
                                        enabled = canAfford,
                                        active = maxed,
                                        onAction = { onUpgrade(track) }
                                    )
                                }
                            }

                            GarageTab.BIKES -> {
                                items(bikes, key = { it.id }) { bike ->
                                    val owned = bike.id in garage.ownedBikes
                                    val equipped = bike.id == garage.equippedBikeId
                                    GarageActionCard(
                                        title = "${bike.name}  •  ${bike.topSpeedMph} MPH",
                                        subtitle = bike.description,
                                        accent = parseHexColor(bike.accentHex),
                                        buttonText = when {
                                            equipped -> "EQUIPPED"
                                            owned -> "EQUIP"
                                            else -> "%,d CR".format(bike.cost)
                                        },
                                        enabled = equipped.not() && (owned || garage.credits >= bike.cost),
                                        active = equipped,
                                        onAction = { onBuyOrEquipBike(bike) }
                                    )
                                }
                            }

                            GarageTab.RIDERS -> {
                                items(riders, key = { it.id }) { rider ->
                                    val owned = rider.id in garage.ownedRiders
                                    val equipped = rider.id == garage.equippedRiderId
                                    GarageActionCard(
                                        title = "${rider.name}  •  ${rider.title}",
                                        subtitle = rider.description,
                                        accent = parseHexColor(rider.accentHex),
                                        buttonText = when {
                                            equipped -> "ACTIVE"
                                            owned -> "SELECT"
                                            else -> "%,d CR".format(rider.cost)
                                        },
                                        enabled = !equipped && (owned || garage.credits >= rider.cost),
                                        active = equipped,
                                        onAction = { onBuyOrEquipRider(rider) }
                                    )
                                }
                            }

                            GarageTab.PARTS -> {
                                items(parts, key = { it.id }) { part ->
                                    val owned = part.id in garage.ownedParts
                                    val equipped = part.id in garage.equippedParts
                                    GarageActionCard(
                                        title = "${part.name}  [${part.slot}]",
                                        subtitle = part.description,
                                        accent = EmberGold,
                                        buttonText = when {
                                            equipped -> "ON"
                                            owned -> "EQUIP"
                                            else -> "%,d CR".format(part.cost)
                                        },
                                        enabled = owned || garage.credits >= part.cost,
                                        active = equipped,
                                        onAction = { onBuyOrEquipPart(part) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GarageStatRow(label: String, value: String, ratio: Float, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            fontFamily = ChakraPetchFontFamily,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = HudTextSecondary,
            modifier = Modifier.width(66.dp)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(7.dp)
                .clip(chamferedShape(4f))
                .background(ObsidianVoid)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(ratio)
                    .background(color)
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = value,
            fontFamily = OrbitronFontFamily,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = HudTextPrimary,
            modifier = Modifier.width(62.dp)
        )
    }
}

@Composable
private fun GarageActionCard(
    title: String,
    subtitle: String,
    accent: Color,
    buttonText: String,
    enabled: Boolean,
    active: Boolean,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(chamferedShape(12f))
            .drawBehind {
                drawDemonFrame(
                    accent = if (active) PlasmaCyan else accent,
                    cutPx = 12f,
                    fillAlpha = 0.92f,
                    showCarbonLines = true
                )
            }
            .padding(horizontal = 12.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(
                text = title,
                fontFamily = OrbitronFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = HudTextPrimary
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontFamily = ChakraPetchFontFamily,
                fontSize = 10.sp,
                color = HudTextSecondary,
                maxLines = 2
            )
        }
        DemonButton(
            label = buttonText,
            icon = if (active) Icons.Default.Check else null,
            accent = if (active) PlasmaCyan else NeonCrimson,
            primary = active || enabled,
            enabled = enabled,
            cutPx = 8f,
            fontSize = 9.sp,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            onClick = onAction
        )
    }
}
