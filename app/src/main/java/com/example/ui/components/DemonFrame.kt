package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DemonGlow
import com.example.ui.theme.EmberGold
import com.example.ui.theme.HudTextPrimary
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OrbitronFontFamily

/**
 * Shared Demon Concept Art border & button system modeled directly on the
 * "DEMON RIDER Arcade Racing HUD & UI Asset Sheet":
 *  - Dark brushed-carbon metallic base with subtle diagonal tech weave
 *  - Double-beveled glowing crimson frame with outer metallic gunmetal trim
 *  - Corner slash notches, ember specular strips, and optional twin devil horns
 */

fun demonHexShape() = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    moveTo(w * 0.5f, 0f)
    lineTo(w, h * 0.25f)
    lineTo(w, h * 0.75f)
    lineTo(w * 0.5f, h)
    lineTo(0f, h * 0.75f)
    lineTo(0f, h * 0.25f)
    close()
}

fun demonWingShape(cutPx: Float = 16f) = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    val c = cutPx.coerceAtMost(size.minDimension * 0.34f)
    moveTo(c, 0f)
    lineTo(w - c, 0f)
    lineTo(w, h * 0.38f)
    lineTo(w - c * 0.75f, h)
    lineTo(c * 0.75f, h)
    lineTo(0f, h * 0.38f)
    close()
}

private fun buildChamferPath(w: Float, h: Float, c: Float): Path = Path().apply {
    val cut = c.coerceAtMost(minOf(w, h) * 0.34f)
    moveTo(cut, 0f)
    lineTo(w - cut, 0f)
    lineTo(w, cut)
    lineTo(w, h - cut)
    lineTo(w - cut, h)
    lineTo(cut, h)
    lineTo(0f, h - cut)
    lineTo(0f, cut)
    close()
}

/**
 * Draws the multi-layered concept-art metallic carbon + glowing neon-red border.
 */
fun DrawScope.drawDemonFrame(
    accent: Color = NeonCrimson,
    cutPx: Float = 16f,
    fillAlpha: Float = 0.92f,
    showHorns: Boolean = false,
    showCarbonLines: Boolean = true,
    glowStrength: Float = 1f
) {
    val w = size.width
    val h = size.height
    val c = cutPx.coerceAtMost(minOf(w, h) * 0.34f)
    val outer = buildChamferPath(w, h, c)

    // Soft outer neon halo glow
    drawPath(
        path = outer,
        color = accent.copy(alpha = 0.22f * glowStrength),
        style = Stroke(width = 7f, join = StrokeJoin.Miter)
    )

    // Dark carbon base fill
    drawPath(
        path = outer,
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFF1F161E).copy(alpha = fillAlpha),
                Color(0xFF0E0A11).copy(alpha = fillAlpha),
                Color(0xFF190F17).copy(alpha = fillAlpha)
            )
        )
    )

    // Diagonal carbon-tech hatch stripes
    if (showCarbonLines) {
        val step = 12f
        var x = -h
        while (x < w + h) {
            drawLine(
                color = Color.White.copy(alpha = 0.032f),
                start = Offset(x, 0f),
                end = Offset(x + h * 0.55f, h),
                strokeWidth = 2f
            )
            x += step
        }
    }

    // Gunmetal outer bevel trim
    drawPath(
        path = outer,
        color = Color(0xFF4C444D).copy(alpha = 0.85f),
        style = Stroke(width = 3.2f, join = StrokeJoin.Miter)
    )

    // Inner glowing accent frame
    val inset = 3.2f
    val inner = Path().apply {
        val ic = (c - inset * 0.5f).coerceAtLeast(3f)
        moveTo(inset + ic, inset)
        lineTo(w - inset - ic, inset)
        lineTo(w - inset, inset + ic)
        lineTo(w - inset, h - inset - ic)
        lineTo(w - inset - ic, h - inset)
        lineTo(inset + ic, h - inset)
        lineTo(inset, h - inset - ic)
        lineTo(inset, inset + ic)
        close()
    }
    drawPath(
        path = inner,
        brush = Brush.linearGradient(
            colors = listOf(accent, Color(0xFFFF7A82).copy(alpha = 0.9f), accent),
            start = Offset(0f, 0f),
            end = Offset(w, h)
        ),
        style = Stroke(width = 2.0f)
    )

    // Concept-art corner slash armor notches (top-left, top-right, bottom-left, bottom-right)
    val tickLen = (c * 1.1f).coerceIn(8f, 18f)
    drawLine(Color(0xFFFFE5E8).copy(alpha = 0.85f), Offset(c + 2f, 2.5f), Offset(c + 2f + tickLen, 2.5f), 2.5f, StrokeCap.Round)
    drawLine(accent, Offset(w - c - 2f - tickLen, h - 2.5f), Offset(w - c - 2f, h - 2.5f), 2.8f, StrokeCap.Round)

    // Top-side bright ember underline on bottom edge
    drawLine(
        brush = Brush.horizontalGradient(listOf(Color.Transparent, accent.copy(alpha = 0.85f), Color.Transparent)),
        start = Offset(w * 0.16f, h - 5.5f),
        end = Offset(w * 0.84f, h - 5.5f),
        strokeWidth = 1.6f
    )

    // Optional mini demon horns crowning top corners
    if (showHorns) {
        for (side in listOf(-1f, 1f)) {
            val bx = if (side < 0f) c * 1.1f else w - c * 1.1f
            val horn = Path().apply {
                moveTo(bx, 1f)
                quadraticTo(bx + side * 8f, -10f, bx + side * 4f, -16f)
                quadraticTo(bx + side * 1f, -8f, bx - side * 7f, 1f)
                close()
            }
            drawPath(horn, color = accent)
            drawPath(horn, color = Color(0xFFFFD6DA).copy(alpha = 0.65f), style = Stroke(0.9f))
        }
    }
}

/**
 * Reusable concept-art chamfered dark carbon panel with double-beveled glowing crimson border.
 */
@Composable
fun DemonPanelBox(
    modifier: Modifier = Modifier,
    accent: Color = NeonCrimson,
    cutPx: Float = 16f,
    fillAlpha: Float = 0.92f,
    showHorns: Boolean = false,
    showCarbonLines: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(12.dp),
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .clip(chamferedShape(cutPx))
            .drawBehind {
                drawDemonFrame(
                    accent = accent,
                    cutPx = cutPx,
                    fillAlpha = fillAlpha,
                    showHorns = showHorns,
                    showCarbonLines = showCarbonLines
                )
            }
            .padding(contentPadding),
        contentAlignment = contentAlignment,
        content = content
    )
}

/**
 * Concept-art styled angular action button for menus, modals, garage, stage select & settings.
 */
@Composable
fun DemonButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accent: Color = NeonCrimson,
    primary: Boolean = false,
    enabled: Boolean = true,
    cutPx: Float = 14f,
    fontSize: TextUnit = 11.sp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val effectiveAccent = if (!enabled) Color(0xFF4A424B) else accent

    Box(
        modifier = modifier
            .scale(if (pressed && enabled) 0.96f else 1f)
            .clip(chamferedShape(cutPx))
            .drawBehind {
                val w = size.width
                val h = size.height
                val p = buildChamferPath(w, h, cutPx)
                if (primary && enabled) {
                    drawPath(
                        path = p,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                accent.copy(alpha = if (pressed) 1f else 0.95f),
                                Color(0xFF8C0D1D),
                                accent.copy(alpha = 0.85f)
                            )
                        )
                    )
                    drawPath(
                        path = p,
                        color = Color.White.copy(alpha = if (pressed) 0.95f else 0.72f),
                        style = Stroke(width = 2.2f)
                    )
                    drawLine(
                        brush = Brush.horizontalGradient(listOf(Color.Transparent, EmberGold, Color.Transparent)),
                        start = Offset(w * 0.14f, 3f),
                        end = Offset(w * 0.86f, 3f),
                        strokeWidth = 2.2f
                    )
                } else {
                    drawDemonFrame(
                        accent = effectiveAccent,
                        cutPx = cutPx,
                        fillAlpha = if (pressed) 0.98f else 0.90f,
                        showCarbonLines = true,
                        glowStrength = if (pressed) 1.6f else 0.85f
                    )
                }
            }
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (primary && enabled) Color.White else if (enabled) effectiveAccent else Color(0xFF7B6F7A),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = label,
                fontFamily = OrbitronFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = fontSize,
                color = if (primary && enabled) Color.White else if (enabled) HudTextPrimary else Color(0xFF7B6F7A),
                letterSpacing = 1.sp
            )
        }
    }
}

/**
 * Hexagonal concept-art glowing badge framing racing icons (Turbo, Shield, Wrench, Gear, Flags).
 */
@Composable
fun DemonIconBadge(
    icon: ImageVector,
    accent: Color = NeonCrimson,
    size: Dp = 36.dp,
    contentDescription: String? = null
) {
    Box(
        modifier = Modifier
            .size(size)
            .drawBehind {
                val w = this.size.width
                val h = this.size.height
                val hex = Path().apply {
                    moveTo(w * 0.5f, 1.5f)
                    lineTo(w - 1.5f, h * 0.25f)
                    lineTo(w - 1.5f, h * 0.75f)
                    lineTo(w * 0.5f, h - 1.5f)
                    lineTo(1.5f, h * 0.75f)
                    lineTo(1.5f, h * 0.25f)
                    close()
                }
                drawPath(
                    path = hex,
                    brush = Brush.verticalGradient(listOf(Color(0xFF2B131A), ObsidianVoid))
                )
                drawPath(hex, color = accent, style = Stroke(width = 2.2f))
                drawPath(hex, color = accent.copy(alpha = 0.28f), style = Stroke(width = 5f))
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = accent,
            modifier = Modifier.size(size * 0.52f)
        )
    }
}

/**
 * Mini demon-bordered HUD chip matching the concept sheet's sharp telemetry strips.
 */
@Composable
fun DemonTagChip(
    text: String,
    accent: Color = DemonGlow,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(chamferedShape(8f))
            .background(ObsidianVoid.copy(alpha = 0.85f))
            .drawBehind {
                drawDemonFrame(
                    accent = accent,
                    cutPx = 8f,
                    fillAlpha = 0.9f,
                    showCarbonLines = false,
                    glowStrength = 0.6f
                )
            }
            .padding(horizontal = 9.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontFamily = OrbitronFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            color = accent,
            letterSpacing = 0.8.sp
        )
    }
}
