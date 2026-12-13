package com.example.controlEditor

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ControlButtonConfig
import com.example.data.ControlButtonId
import com.example.data.ControlLayoutConfig
import com.example.ui.components.DemonButton
import com.example.ui.components.chamferedShape
import com.example.ui.components.drawDemonFrame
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
import kotlin.math.roundToInt

/**
 * Interactive §13 Control Editor:
 *  - Drag any button freely inside safe bounds
 *  - Drag bottom-right corner handle to resize
 *  - Per-button opacity slider + show/hide toggle
 *  - Global opacity slider, Reset, and Save -> controlLayout.json
 */
@Composable
fun ControlEditorScreen(
    initialLayout: ControlLayoutConfig,
    onSave: (ControlLayoutConfig) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    var workingLayout by remember(initialLayout) { mutableStateOf(initialLayout) }
    var selectedId by remember { mutableStateOf(ControlButtonId.THROTTLE) }
    val density = LocalDensity.current

    fun updateButton(id: ControlButtonId, transform: (ControlButtonConfig) -> ControlButtonConfig) {
        val current = workingLayout.buttons[id] ?: return
        val updated = workingLayout.buttons.toMutableMap().apply { put(id, transform(current)) }
        workingLayout = workingLayout.copy(buttons = updated)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(ObsidianVoid, Color(0xFF1A0D18), ObsidianVoid))
            )
    ) {
        // Subtle editor grid & draggable canvas
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val fullW = with(density) { maxWidth.toPx() }
            val fullH = with(density) { maxHeight.toPx() }

            // Interactive buttons
            workingLayout.buttons.values.forEach { cfg ->
                val isSelected = cfg.id == selectedId
                val bwPx = cfg.w * fullW
                val bhPx = cfg.h * fullH
                val leftPx = (cfg.x * fullW - bwPx * 0.5f).roundToInt()
                val topPx = (cfg.y * fullH - bhPx * 0.5f).roundToInt()
                val effAlpha = if (cfg.visible) (cfg.opacity * workingLayout.globalOpacity).coerceIn(0.25f, 1f) else 0.25f
                val borderColor = if (isSelected) PlasmaCyan else NeonCrimson

                Box(
                    modifier = Modifier
                        .offset { IntOffset(leftPx, topPx) }
                        .size(
                            width = with(density) { bwPx.toDp() }.coerceAtLeast(48.dp),
                            height = with(density) { bhPx.toDp() }.coerceAtLeast(48.dp)
                        )
                        .alpha(effAlpha)
                        .clip(chamferedShape(12f))
                        .drawBehind {
                            drawDemonFrame(accent = borderColor, cutPx = 12f, fillAlpha = 0.88f)
                        }
                        .pointerInput(cfg.id, fullW, fullH) {
                            detectDragGestures(
                                onDragStart = { selectedId = cfg.id }
                            ) { change, dragAmount ->
                                change.consume()
                                updateButton(cfg.id) { cur ->
                                    cur.copy(
                                        x = (cur.x + dragAmount.x / fullW).coerceIn(0.04f, 0.96f),
                                        y = (cur.y + dragAmount.y / fullH).coerceIn(0.22f, 0.93f)
                                    )
                                }
                            }
                        }
                        .testTag("editor_btn_${cfg.id.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = cfg.id.defaultLabel,
                            fontFamily = OrbitronFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = if (isSelected) PlasmaCyan else HudTextPrimary
                        )
                        if (!cfg.visible) {
                            Text(
                                text = "HIDDEN",
                                fontFamily = ChakraPetchFontFamily,
                                fontSize = 8.sp,
                                color = DemonGlow
                            )
                        }
                    }

                    // Corner resize handle
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) PlasmaCyan else EmberGold)
                            .pointerInput(cfg.id, fullW, fullH) {
                                detectDragGestures(
                                    onDragStart = { selectedId = cfg.id }
                                ) { change, dragAmount ->
                                    change.consume()
                                    updateButton(cfg.id) { cur ->
                                        cur.copy(
                                            w = (cur.w + dragAmount.x / fullW).coerceIn(0.048f, 0.18f),
                                            h = (cur.h + dragAmount.y / fullH).coerceIn(0.075f, 0.24f)
                                        )
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.OpenInFull,
                            contentDescription = "Resize",
                            tint = ObsidianVoid,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }

        // Top control toolbar
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(chamferedShape(14f))
                    .background(CarbonPanel.copy(alpha = 0.94f))
                    .border(1.5.dp, NeonCrimson, chamferedShape(14f))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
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
                    Column {
                        Text(
                            text = "CONTROL EDITOR",
                            fontFamily = OrbitronFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = HudTextPrimary
                        )
                        Text(
                            text = "Drag buttons to move • Corner handle to resize",
                            fontFamily = ChakraPetchFontFamily,
                            fontSize = 10.sp,
                            color = HudTextSecondary
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    DemonButton(
                        label = stringResource(R.string.btn_reset),
                        icon = Icons.Default.RestartAlt,
                        accent = EmberGold,
                        cutPx = 9f,
                        fontSize = 10.sp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        onClick = { workingLayout = ControlLayoutConfig.defaults() },
                        modifier = Modifier.testTag("editor_reset_btn")
                    )
                    DemonButton(
                        label = stringResource(R.string.btn_save),
                        icon = Icons.Default.Save,
                        accent = NeonCrimson,
                        primary = true,
                        cutPx = 9f,
                        fontSize = 10.sp,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        onClick = { onSave(workingLayout) },
                        modifier = Modifier.testTag("editor_save_btn")
                    )
                }
            }

            // Per-button + Global Opacity bar
            val selected = workingLayout.buttons[selectedId]
            if (selected != null) {
                Row(
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .fillMaxWidth()
                        .clip(chamferedShape(12f))
                        .background(ObsidianVoid.copy(alpha = 0.88f))
                        .border(1.dp, PlasmaCyan.copy(alpha = 0.7f), chamferedShape(12f))
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = selected.id.defaultLabel,
                        fontFamily = OrbitronFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = PlasmaCyan
                    )
                    IconButton(
                        onClick = { updateButton(selected.id) { it.copy(visible = !it.visible) } },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = if (selected.visible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            contentDescription = "Toggle visibility",
                            tint = if (selected.visible) EmberGold else HudTextSecondary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "BTN OPACITY ${(selected.opacity * 100).roundToInt()}%",
                            fontFamily = ChakraPetchFontFamily,
                            fontSize = 9.sp,
                            color = HudTextSecondary
                        )
                        Slider(
                            value = selected.opacity,
                            onValueChange = { v -> updateButton(selected.id) { it.copy(opacity = v) } },
                            valueRange = 0.25f..1f,
                            colors = SliderDefaults.colors(thumbColor = PlasmaCyan, activeTrackColor = PlasmaCyan)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "GLOBAL OPACITY ${(workingLayout.globalOpacity * 100).roundToInt()}%",
                            fontFamily = ChakraPetchFontFamily,
                            fontSize = 9.sp,
                            color = HudTextSecondary
                        )
                        Slider(
                            value = workingLayout.globalOpacity,
                            onValueChange = { v -> workingLayout = workingLayout.copy(globalOpacity = v) },
                            valueRange = 0.25f..1f,
                            colors = SliderDefaults.colors(thumbColor = NeonCrimson, activeTrackColor = NeonCrimson)
                        )
                    }
                }
            }
        }
    }
}
