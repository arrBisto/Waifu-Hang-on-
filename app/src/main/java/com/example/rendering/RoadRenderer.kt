package com.example.rendering

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.R
import com.example.data.QualityLevel
import com.example.physics.ParticleKind
import com.example.physics.PropKind
import com.example.physics.RaceEngine
import com.example.physics.RoadProp
import com.example.physics.RoadSegment
import com.example.physics.TrackBuilder
import com.example.ui.theme.parseHexColor
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * High-performance OutRun / Jake Gordon pseudo-3D road renderer on Jetpack Compose Canvas.
 * Features:
 *  - Continuous metallic guardrails & dense stage-themed roadside props
 *  - Dynamic corner-tracking headlight cone that sweeps with bike lean & curve
 *  - Twin Apex-07 taillight bloom flares, brake-light flash, and sweeping light trails
 *  - Zero per-frame bitmap decoding (preloaded ImageBitmaps) for 120Hz smoothness
 */
@Composable
fun RoadCanvas(
    engine: RaceEngine,
    quality: QualityLevel,
    frameTick: Long,
    modifier: Modifier = Modifier
) {
    val lean1 = ImageBitmap.imageResource(R.drawable.rider_lean_1)
    val lean2 = ImageBitmap.imageResource(R.drawable.rider_lean_2)
    val lean3 = ImageBitmap.imageResource(R.drawable.rider_lean_3)
    val lean4 = ImageBitmap.imageResource(R.drawable.rider_lean_4)
    val rivalBike = ImageBitmap.imageResource(R.drawable.bike_rear_rival)

    val bgNeonCyber = ImageBitmap.imageResource(R.drawable.bg_neon_cyber)
    val bgCherryCoast = ImageBitmap.imageResource(R.drawable.bg_cherry_coast)
    val bgDesertMesa = ImageBitmap.imageResource(R.drawable.bg_desert_mesa)

    val leanSprites = remember(lean1, lean2, lean3, lean4) {
        arrayOf(lean1, lean2, lean3, lean4)
    }

    val stage = engine.stage
    val skyTop = remember(stage.id) { parseHexColor(stage.skyTopHex) }
    val skyBottom = remember(stage.id) { parseHexColor(stage.skyBottomHex) }
    val fogColor = remember(stage.id) { parseHexColor(stage.fogHex) }
    val primaryAccent = remember(stage.id) { parseHexColor(stage.primaryHex) }
    val secondaryAccent = remember(stage.id) { parseHexColor(stage.secondaryHex) }
    val roadBase = remember(stage.id) { parseHexColor(stage.roadTint) }
    val roadAlt = remember(stage.id) { lerp(roadBase, Color.White, 0.055f) }
    val shoulderA = remember(stage.id) { parseHexColor(stage.shoulderA) }
    val shoulderB = remember(stage.id) { parseHexColor(stage.shoulderB) }
    val offroadA = remember(stage.id) { parseHexColor(stage.offroadA) }
    val offroadB = remember(stage.id) { parseHexColor(stage.offroadB) }
    val underglowColor = remember(engine.stats.underglowColorHex) { Color(engine.stats.underglowColorHex) }

    Canvas(modifier = modifier.fillMaxSize()) {
        @Suppress("UNUSED_EXPRESSION")
        frameTick

        val w = size.width
        val h = size.height
        val horizonY = h * 0.42f

        val shakeMag = engine.screenShake * 16f
        val shakeX = if (shakeMag > 0.2f) (Random.nextFloat() - 0.5f) * shakeMag else 0f
        val shakeY = if (shakeMag > 0.2f) (Random.nextFloat() - 0.5f) * shakeMag else 0f

        val baseSeg = engine.findSegment(engine.playerZ)
        val baseIndex = baseSeg.index
        val basePercent = (engine.playerZ % TrackBuilder.SEGMENT_LENGTH) / TrackBuilder.SEGMENT_LENGTH
        val nextSeg = engine.segments.getOrNull(baseIndex + 1) ?: baseSeg
        val playerY = baseSeg.worldY + (nextSeg.worldY - baseSeg.worldY) * basePercent
        val camY = engine.cameraHeight + playerY
        val camDepth = engine.cameraDepth
        val drawDist = quality.drawDistance

        // Look ahead slightly for dynamic headlight steering into corners
        val aheadCurve = (engine.segments.getOrNull(baseIndex + 14)?.curve ?: baseSeg.curve)

        val skyShift = (engine.lean * 0.08f) + (baseSeg.curve * 0.012f) + ((engine.playerZ * 0.000018f) % 1f)

        withTransform({
            translate(shakeX, shakeY)
        }) {
            // 1. Sky gradient + anime parallax backdrop
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(skyTop, skyBottom),
                    startY = 0f,
                    endY = horizonY + 24f
                ),
                size = Size(w, horizonY + 40f)
            )

            drawStageBackdrop(
                theme = stage.theme,
                bgNeonCyber = bgNeonCyber,
                bgCherryCoast = bgCherryCoast,
                bgDesertMesa = bgDesertMesa,
                horizonY = horizonY,
                skyShift = skyShift,
                elapsed = engine.elapsedSec,
                primaryAccent = primaryAccent,
                secondaryAccent = secondaryAccent
            )

            drawRect(
                color = offroadA,
                topLeft = Offset(0f, horizonY - 2f),
                size = Size(w, h - horizonY + 12f)
            )

            // 2. Pseudo-3D projected road segments + continuous metallic guardrails
            val segments = engine.segments
            var maxY = h
            var dx = -(baseSeg.curve * basePercent)
            var x = 0f

            data class ProjectedSeg(
                val seg: RoadSegment,
                val screenX: Float,
                val screenY: Float,
                val screenW: Float,
                val scale: Float,
                val clipY: Float,
                val fog: Float
            )

            val visibleSegs = ArrayList<ProjectedSeg>(drawDist)
            val roadHalfWidth = TrackBuilder.ROAD_WIDTH * 0.5f
            val railBaseColor = when (stage.theme) {
                "CYBER" -> Color(0xFF4A5870)
                "CHERRY" -> Color(0xFF8C868B)
                "FOREST" -> Color(0xFF4C6356)
                else -> Color(0xFF5A3735)
            }

            for (n in 1..drawDist) {
                val segIdx = baseIndex + n
                if (segIdx >= segments.size) break
                val seg = segments[segIdx]

                val relZ = (seg.z - engine.playerZ).coerceAtLeast(10f)
                val scale = camDepth / relZ
                val projX = ((1f + scale * (x - engine.playerX * roadHalfWidth)) * w * 0.5f)
                val projY = ((1f - scale * (seg.worldY - camY)) * h * 0.5f)
                val projW = (scale * roadHalfWidth * w * 0.5f).coerceAtLeast(1f)

                x += dx
                dx += seg.curve

                if (projY >= maxY) continue

                val prevSeg = visibleSegs.lastOrNull()
                val fog = (n.toFloat() / drawDist.toFloat()).let { it * it }.coerceIn(0f, 1f)

                if (prevSeg != null) {
                    val y1 = prevSeg.screenY
                    val y2 = projY
                    val x1 = prevSeg.screenX
                    val x2 = projX
                    val w1 = prevSeg.screenW
                    val w2 = projW

                    if (y2 < y1) {
                        val alt = seg.colorAlt
                        val offColor = lerp(if (alt) offroadA else offroadB, fogColor, fog * 0.84f)
                        val rmbColor = lerp(if (alt) shoulderA else shoulderB, fogColor, fog * 0.68f)
                        val rdColor = lerp(if (alt) roadBase else roadAlt, fogColor, fog * 0.78f)

                        drawRect(
                            color = offColor,
                            topLeft = Offset(-20f, y2),
                            size = Size(w + 40f, (y1 - y2) + 1.5f)
                        )

                        // Rumble strips
                        val r1 = w1 * 1.18f
                        val r2 = w2 * 1.18f
                        drawTrapezoid(x1, y1, r1, x2, y2, r2, rmbColor)

                        // Asphalt road surface
                        drawTrapezoid(x1, y1, w1, x2, y2, w2, rdColor)

                        // Continuous highway steel guardrails flanking both shoulders
                        if (n < 110) {
                            val railColor = lerp(if (alt) railBaseColor else railBaseColor.copy(alpha = 0.8f), fogColor, fog * 0.78f)
                            val railOffset1 = w1 * 1.24f
                            val railOffset2 = w2 * 1.24f
                            val railH1 = (w1 * 0.085f).coerceAtLeast(1.5f)
                            val railH2 = (w2 * 0.085f).coerceAtLeast(1f)
                            // Left & right barrier rails
                            drawRailQuad(x1 - railOffset1, y1, railH1, x2 - railOffset2, y2, railH2, railColor)
                            drawRailQuad(x1 + railOffset1, y1, railH1, x2 + railOffset2, y2, railH2, railColor)

                            // Glowing strip embedded along the guardrail on night/theme stages
                            if (stage.night && engine.lightsOn && n < 80) {
                                val stripCol = if (alt) primaryAccent else secondaryAccent
                                drawRailQuad(
                                    x1 - railOffset1, y1 - railH1 * 0.6f, (railH1 * 0.25f).coerceAtLeast(1f),
                                    x2 - railOffset2, y2 - railH2 * 0.6f, (railH2 * 0.25f).coerceAtLeast(0.8f),
                                    stripCol.copy(alpha = 0.65f * (1f - fog))
                                )
                                drawRailQuad(
                                    x1 + railOffset1, y1 - railH1 * 0.6f, (railH1 * 0.25f).coerceAtLeast(1f),
                                    x2 + railOffset2, y2 - railH2 * 0.6f, (railH2 * 0.25f).coerceAtLeast(0.8f),
                                    stripCol.copy(alpha = 0.65f * (1f - fog))
                                )
                            }
                        }

                        // Lane dash markings
                        if (alt) {
                            val laneColor = lerp(Color(0xFFEAF2FF), fogColor, fog * 0.58f)
                            drawTrapezoid(x1, y1, w1 * 0.032f, x2, y2, w2 * 0.032f, laneColor)
                            val subColor = laneColor.copy(alpha = 0.34f)
                            drawTrapezoid(x1 - w1 * 0.45f, y1, w1 * 0.017f, x2 - w2 * 0.45f, y2, w2 * 0.017f, subColor)
                            drawTrapezoid(x1 + w1 * 0.45f, y1, w1 * 0.017f, x2 + w2 * 0.45f, y2, w2 * 0.017f, subColor)
                        }

                        // Wet-road neon reflection sheen in Cyber stage
                        if (stage.theme == "CYBER" && alt && n < 56) {
                            drawTrapezoid(
                                x1, y1, w1 * 0.65f,
                                x2, y2, w2 * 0.65f,
                                primaryAccent.copy(alpha = 0.065f * (1f - fog))
                            )
                        }
                    }
                }

                visibleSegs.add(ProjectedSeg(seg, projX, projY, projW, scale, maxY, fog))
                maxY = projY
            }

            // 3. DYNAMIC STEERING HEADLIGHT CONE — sweeps, skews, and bends as the bike turns into corners!
            if (engine.lightsOn && engine.speedMph >= 0f) {
                val riderOriginX = w * 0.5f + engine.lean * (w * 0.038f)
                val riderOriginY = h * 0.675f
                val steerAim = (engine.lean * w * 0.25f) + (aheadCurve * w * 0.028f)
                val farCenterX = (w * 0.5f + steerAim).coerceIn(w * 0.08f, w * 0.92f)
                val farY = (horizonY + h * 0.035f - abs(engine.lean) * h * 0.015f)
                val farHalfSpread = w * (0.165f + (if (engine.isNosActive) 0.045f else 0f))
                val beamTilt = engine.lean * 28f

                val beamIntensity = (if (stage.night) 0.28f else 0.10f) + (engine.stats.lightingLevel * 0.032f)
                val outerBeam = Path().apply {
                    moveTo(riderOriginX - w * 0.026f, riderOriginY)
                    lineTo(riderOriginX + w * 0.026f, riderOriginY)
                    quadraticTo(
                        (riderOriginX + farCenterX) * 0.5f + farHalfSpread * 0.6f,
                        (riderOriginY + farY) * 0.5f,
                        farCenterX + farHalfSpread,
                        farY + beamTilt
                    )
                    lineTo(farCenterX - farHalfSpread, farY - beamTilt)
                    quadraticTo(
                        (riderOriginX + farCenterX) * 0.5f - farHalfSpread * 0.6f,
                        (riderOriginY + farY) * 0.5f,
                        riderOriginX - w * 0.026f,
                        riderOriginY
                    )
                    close()
                }
                drawPath(
                    path = outerBeam,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFFFFF5D1).copy(alpha = beamIntensity * 0.95f),
                            Color(0xFFFFFCE8).copy(alpha = beamIntensity * 0.45f),
                            Color.Transparent
                        ),
                        start = Offset(riderOriginX, riderOriginY),
                        end = Offset(farCenterX, farY)
                    )
                )

                // Focused high-beam center lance aimed straight where the front wheel points
                val innerHalfSpread = w * 0.075f
                val innerBeam = Path().apply {
                    moveTo(riderOriginX - w * 0.012f, riderOriginY)
                    lineTo(riderOriginX + w * 0.012f, riderOriginY)
                    lineTo(farCenterX + innerHalfSpread, farY + beamTilt * 0.5f)
                    lineTo(farCenterX - innerHalfSpread, farY - beamTilt * 0.5f)
                    close()
                }
                drawPath(
                    path = innerBeam,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = beamIntensity * 0.85f),
                            Color(0xFFFFF4C2).copy(alpha = beamIntensity * 0.25f),
                            Color.Transparent
                        ),
                        start = Offset(riderOriginX, riderOriginY),
                        end = Offset(farCenterX, farY)
                    )
                )
            }

            // 4. Draw props, checkpoint arches, and rival bikes back-to-front
            val rivalMap = HashMap<Int, MutableList<com.example.physics.RivalBike>>()
            for (r in engine.rivals) {
                val rIdx = (r.z / TrackBuilder.SEGMENT_LENGTH).toInt()
                if (rIdx in (baseIndex + 1)..(baseIndex + drawDist)) {
                    rivalMap.getOrPut(rIdx) { ArrayList(2) }.add(r)
                }
            }

            for (i in visibleSegs.indices.reversed()) {
                val ps = visibleSegs[i]
                val seg = ps.seg

                if (seg.props.isNotEmpty() && ps.screenW > 3.5f) {
                    clipRect(left = 0f, top = 0f, right = w, bottom = ps.clipY) {
                        for (prop in seg.props) {
                            drawProp(
                                prop = prop,
                                segX = ps.screenX,
                                segY = ps.screenY,
                                segW = ps.screenW,
                                fog = ps.fog,
                                elapsed = engine.elapsedSec,
                                primaryAccent = primaryAccent,
                                secondaryAccent = secondaryAccent
                            )
                        }
                    }
                }

                if (seg.isCheckpoint || seg.isFinish || seg.isStart) {
                    clipRect(left = 0f, top = 0f, right = w, bottom = ps.clipY) {
                        drawGantryArch(
                            segX = ps.screenX,
                            segY = ps.screenY,
                            segW = ps.screenW,
                            isFinish = seg.isFinish,
                            isStart = seg.isStart,
                            elapsed = engine.elapsedSec
                        )
                    }
                }

                rivalMap[seg.index]?.forEach { r ->
                    clipRect(left = 0f, top = 0f, right = w, bottom = ps.clipY) {
                        val rx = ps.screenX + r.laneX * ps.screenW
                        val ry = ps.screenY
                        val bikeH = (ps.screenW * 0.42f).coerceIn(10f, h * 0.46f)
                        val bikeW = bikeH * (rivalBike.width.toFloat() / rivalBike.height.toFloat())
                        drawOval(
                            color = Color.Black.copy(alpha = 0.55f),
                            topLeft = Offset(rx - bikeW * 0.52f, ry - bikeH * 0.08f),
                            size = Size(bikeW * 1.04f, bikeH * 0.14f)
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xDDFF2438), Color.Transparent),
                                center = Offset(rx, ry - bikeH * 0.62f),
                                radius = bikeW * 0.52f
                            ),
                            center = Offset(rx, ry - bikeH * 0.62f),
                            radius = bikeW * 0.52f
                        )
                        drawImage(
                            image = rivalBike,
                            dstOffset = IntOffset((rx - bikeW * 0.5f).roundToInt(), (ry - bikeH).roundToInt()),
                            dstSize = IntSize(bikeW.roundToInt().coerceAtLeast(1), bikeH.roundToInt().coerceAtLeast(1)),
                            colorFilter = ColorFilter.tint(Color(r.tintArgb).copy(alpha = 0.35f), BlendMode.SrcAtop)
                        )
                    }
                }
            }

            // 5. Player Apex-07 Demon Rider sprite (anchored cleanly ABOVE the bottom speed clock!)
            val riderAnchorX = w * 0.5f + engine.lean * (w * 0.022f)
            val microBounce = if (engine.speedMph > 25f) sin(engine.elapsedSec * 28f) * 2.2f else 0f
            val riderAnchorY = h * 0.76f + microBounce
            val speedNorm = (engine.speedMph / engine.stats.topSpeedMph).coerceIn(0f, 1.35f)

            // Underglow neon pool under bike (always visible, amplified by Lighting upgrade & NOS)
            val glowAlpha = (if (engine.lightsOn) 0.62f else 0.28f) +
                engine.stats.lightingLevel * 0.06f +
                (if (engine.isNosActive) 0.26f else 0f)
            val glowWidth = w * (0.14f + (if (engine.isNosActive) 0.045f else 0f))
            val glowHeight = h * 0.075f
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        underglowColor.copy(alpha = glowAlpha.coerceAtMost(0.95f)),
                        underglowColor.copy(alpha = glowAlpha * 0.35f),
                        Color.Transparent
                    ),
                    center = Offset(riderAnchorX, riderAnchorY - glowHeight * 0.22f),
                    radius = glowWidth * 0.6f
                ),
                topLeft = Offset(riderAnchorX - glowWidth * 0.5f, riderAnchorY - glowHeight * 0.72f),
                size = Size(glowWidth, glowHeight)
            )

            // NOS afterimage trail ghosts
            val spriteIdx = (engine.leanStage - 1).coerceIn(0, 3)
            val sprite = leanSprites[spriteIdx]
            val mirrorLeft = engine.lean < -0.15f
            val baseHeight = when (engine.leanStage) {
                1 -> h * 0.345f
                2 -> h * 0.335f
                3 -> h * 0.320f
                else -> h * 0.305f
            }
            val drawH = baseHeight * engine.nosSquash
            val drawW = drawH * (sprite.width.toFloat() / sprite.height.toFloat()) * (1f / engine.nosSquash.coerceAtLeast(0.9f))
            val alpha = if (engine.isInvulnerableBlinking()) 0.45f else 1.0f

            for (g in engine.ghosts) {
                val gImg = leanSprites[(g.leanStage - 1).coerceIn(0, 3)]
                val gH = h * 0.31f * (0.94f + g.alpha * 0.1f)
                val gW = gH * (gImg.width.toFloat() / gImg.height.toFloat())
                withTransform({
                    if (g.mirror) scale(-1f, 1f, pivot = Offset(riderAnchorX, riderAnchorY))
                }) {
                    drawImage(
                        image = gImg,
                        dstOffset = IntOffset(
                            (riderAnchorX - gW * 0.5f - (if (g.mirror) -1 else 1) * 14f * (1f - g.alpha)).roundToInt(),
                            (riderAnchorY - gH).roundToInt()
                        ),
                        dstSize = IntSize(gW.roundToInt().coerceAtLeast(1), gH.roundToInt().coerceAtLeast(1)),
                        alpha = g.alpha * 0.65f,
                        colorFilter = ColorFilter.tint(Color(0xFF00E5FF), BlendMode.SrcAtop)
                    )
                }
            }

            // Ground contact shadow
            drawOval(
                color = Color.Black.copy(alpha = 0.62f),
                topLeft = Offset(riderAnchorX - drawW * 0.42f, riderAnchorY - h * 0.03f),
                size = Size(drawW * 0.84f, h * 0.055f)
            )

            // Main player sprite
            withTransform({
                if (mirrorLeft) {
                    scale(-1f, 1f, pivot = Offset(riderAnchorX, riderAnchorY))
                }
            }) {
                drawImage(
                    image = sprite,
                    dstOffset = IntOffset((riderAnchorX - drawW * 0.5f).roundToInt(), (riderAnchorY - drawH).roundToInt()),
                    dstSize = IntSize(drawW.roundToInt().coerceAtLeast(1), drawH.roundToInt().coerceAtLeast(1)),
                    alpha = alpha
                )
            }

            // 5b. TWIN TAILLIGHT GLOW, BRAKE FLASH & SWEEPING LIGHT TRAILS right on the Apex-07 bike!
            val leanSign = if (mirrorLeft) -1f else 1f
            val tailCenterOffsetX = when (engine.leanStage) {
                1 -> 0f
                2 -> leanSign * drawW * 0.02f
                3 -> leanSign * -drawW * 0.03f
                else -> leanSign * -drawW * 0.05f
            }
            val tailCenterY = riderAnchorY - drawH * when (engine.leanStage) {
                1 -> 0.56f
                2 -> 0.56f
                3 -> 0.53f
                else -> 0.50f
            }
            val lampHalfGap = drawW * (if (engine.leanStage >= 3) 0.095f else 0.085f)
            val lampTiltY = leanSign * (engine.leanStage - 1) * 2.8f
            val leftLamp = Offset(riderAnchorX + tailCenterOffsetX - lampHalfGap, tailCenterY + lampTiltY)
            val rightLamp = Offset(riderAnchorX + tailCenterOffsetX + lampHalfGap, tailCenterY - lampTiltY)

            val brakeActive = engine.isBraking
            val tailPrimary = when {
                engine.isNosActive -> Color(0xFF00F0FF)
                brakeActive -> Color(0xFFFF1A2E)
                else -> Color(0xFFFF2A3E)
            }
            val flareRadius = when {
                brakeActive -> 36f
                engine.isNosActive -> 34f
                engine.lightsOn -> 24f
                else -> 13f
            }
            val flareAlpha = when {
                brakeActive -> 0.96f
                engine.isNosActive -> 0.92f
                engine.lightsOn -> 0.72f
                else -> 0.35f
            }

            // Radiant blooms on both twin curved taillights
            for (pt in listOf(leftLamp, rightLamp)) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = flareAlpha * 0.85f),
                            tailPrimary.copy(alpha = flareAlpha * 0.75f),
                            tailPrimary.copy(alpha = 0f)
                        ),
                        center = pt,
                        radius = flareRadius
                    ),
                    center = pt,
                    radius = flareRadius
                )
            }

            // Sweeping motion taillight ribbons when moving fast (curve dynamically into leans!)
            if (engine.speedMph > 25f && (engine.lightsOn || brakeActive || engine.isNosActive)) {
                val trailLen = h * (0.03f + speedNorm * 0.085f) * (if (engine.isNosActive) 1.45f else if (brakeActive) 1.15f else 1f)
                val trailColor = if (engine.isNosActive) Color(0xFF00F0FF) else Color(0xFFFF2438)
                for (pt in listOf(leftLamp, rightLamp)) {
                    val endX = pt.x - engine.lean * 42f
                    val endY = (pt.y + trailLen).coerceAtMost(h * 0.785f)
                    val ribbon = Path().apply {
                        moveTo(pt.x, pt.y)
                        quadraticTo(pt.x - engine.lean * 14f, (pt.y + endY) * 0.5f, endX, endY)
                    }
                    drawPath(
                        path = ribbon,
                        brush = Brush.verticalGradient(
                            colors = listOf(trailColor.copy(alpha = flareAlpha * 0.85f), Color.Transparent),
                            startY = pt.y,
                            endY = endY
                        ),
                        style = Stroke(width = if (engine.isNosActive || brakeActive) 7.5f else 5f, cap = StrokeCap.Round)
                    )
                }
            }

            // White-hot NOS exhaust burst bloom
            if (engine.isNosActive) {
                val flareX = riderAnchorX + leanSign * drawW * 0.14f
                val flareY = riderAnchorY - drawH * 0.25f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White, Color(0xCC00E5FF), Color.Transparent),
                        center = Offset(flareX, flareY),
                        radius = 42f + (sin(engine.elapsedSec * 60f) * 8f)
                    ),
                    center = Offset(flareX, flareY),
                    radius = 48f
                )
            }

            // 6. VFX Particles (sparks, drift smoke, flames, weather)
            for (p in engine.particles) {
                val px = p.x * w
                val py = p.y * h
                val col = Color(p.colorArgb)
                when (p.kind) {
                    ParticleKind.WEATHER_RAIN -> {
                        drawLine(
                            color = col,
                            start = Offset(px, py),
                            end = Offset(px - 6f, py + p.size),
                            strokeWidth = 1.6f
                        )
                    }
                    ParticleKind.WEATHER_PETAL -> {
                        drawOval(
                            color = col,
                            topLeft = Offset(px, py),
                            size = Size(p.size * 1.3f, p.size * 0.72f)
                        )
                    }
                    ParticleKind.SPARK -> {
                        val lifeA = (p.life / p.maxLife).coerceIn(0f, 1f)
                        drawLine(
                            color = col.copy(alpha = lifeA),
                            start = Offset(px, py),
                            end = Offset(px - p.vx * 36f, py - p.vy * 36f),
                            strokeWidth = p.size * 0.7f,
                            cap = StrokeCap.Round
                        )
                    }
                    ParticleKind.SMOKE -> {
                        val lifeA = (p.life / p.maxLife).coerceIn(0f, 1f)
                        drawCircle(
                            color = col.copy(alpha = lifeA * 0.45f),
                            radius = p.size * (1.8f - lifeA * 0.8f),
                            center = Offset(px, py)
                        )
                    }
                    ParticleKind.FLAME -> {
                        val lifeA = (p.life / p.maxLife).coerceIn(0f, 1f)
                        drawCircle(
                            color = col.copy(alpha = lifeA * 0.85f),
                            radius = p.size * lifeA,
                            center = Offset(px, py)
                        )
                    }
                    else -> {
                        drawCircle(color = col, radius = p.size * 0.55f, center = Offset(px, py))
                    }
                }
            }

            // 7. Anime Speed Lines above ~72% top speed
            val speedLineFactor = ((speedNorm - 0.72f) / 0.35f).coerceIn(0f, 1f)
            if (speedLineFactor > 0.02f) {
                val cx = w * 0.5f
                val cy = horizonY + h * 0.06f
                val count = if (quality == QualityLevel.HIGH) 22 else 12
                val lineColor = if (engine.isNosActive) Color(0xFF00F0FF) else Color.White
                for (i in 0 until count) {
                    val angle = ((i.toFloat() / count) * Math.PI * 2.0) + (engine.elapsedSec * 1.4)
                    val rStart = w * (0.31f + ((i * 19 + (engine.elapsedSec * 25).toInt()) % 10) * 0.015f)
                    val rEnd = w * 0.72f
                    val sx = cx + cos(angle).toFloat() * rStart
                    val sy = cy + sin(angle).toFloat() * rStart * 0.55f
                    val ex = cx + cos(angle).toFloat() * rEnd
                    val ey = cy + sin(angle).toFloat() * rEnd * 0.55f
                    drawLine(
                        color = lineColor.copy(alpha = speedLineFactor * 0.32f),
                        start = Offset(sx, sy),
                        end = Offset(ex, ey),
                        strokeWidth = if (engine.isNosActive) 3.2f else 2f
                    )
                }
            }
        }

        // 8. Post-processing overlays
        if (engine.isNosActive) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color(0x5500E5FF)),
                    center = Offset(w * 0.5f, h * 0.5f),
                    radius = w * 0.62f
                ),
                size = size
            )
        }
        if (engine.crashVignette > 0.02f) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color(0xFFFF1A2E).copy(alpha = engine.crashVignette * 0.72f)),
                    center = Offset(w * 0.5f, h * 0.5f),
                    radius = w * 0.58f
                ),
                size = size
            )
        }
        if (engine.checkpointFlash > 0.02f) {
            drawRect(
                color = Color.White.copy(alpha = engine.checkpointFlash * 0.42f),
                size = size
            )
        }
    }
}

private fun DrawScope.drawRailQuad(
    x1: Float, y1: Float, h1: Float,
    x2: Float, y2: Float, h2: Float,
    color: Color
) {
    val path = Path().apply {
        moveTo(x1, y1)
        lineTo(x1, y1 - h1)
        lineTo(x2, y2 - h2)
        lineTo(x2, y2)
        close()
    }
    drawPath(path, color = color)
}

private fun DrawScope.drawStageBackdrop(
    theme: String,
    bgNeonCyber: ImageBitmap,
    bgCherryCoast: ImageBitmap,
    bgDesertMesa: ImageBitmap,
    horizonY: Float,
    skyShift: Float,
    elapsed: Float,
    primaryAccent: Color,
    secondaryAccent: Color
) {
    val w = size.width
    when (theme) {
        "CYBER" -> {
            val drawW = w * 1.25f
            val shiftPx = ((skyShift * w * 0.6f) % drawW)
            drawImage(bgNeonCyber, dstOffset = IntOffset((-shiftPx).roundToInt(), 0), dstSize = IntSize(drawW.roundToInt(), (horizonY + 18f).roundToInt()), alpha = 0.94f)
            drawImage(bgNeonCyber, dstOffset = IntOffset((drawW - shiftPx).roundToInt(), 0), dstSize = IntSize(drawW.roundToInt(), (horizonY + 18f).roundToInt()), alpha = 0.94f)
        }

        "CHERRY" -> {
            val drawW = w * 1.25f
            val shiftPx = ((skyShift * w * 0.45f) % drawW)
            drawImage(bgCherryCoast, dstOffset = IntOffset((-shiftPx).roundToInt(), 0), dstSize = IntSize(drawW.roundToInt(), (horizonY + 20f).roundToInt()), alpha = 0.96f)
            drawImage(bgCherryCoast, dstOffset = IntOffset((drawW - shiftPx).roundToInt(), 0), dstSize = IntSize(drawW.roundToInt(), (horizonY + 20f).roundToInt()), alpha = 0.96f)
        }

        "FOREST" -> {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFF2B2), secondaryAccent.copy(alpha = 0.35f), Color.Transparent),
                    center = Offset(w * 0.66f, horizonY * 0.42f),
                    radius = horizonY * 0.55f
                ),
                center = Offset(w * 0.66f, horizonY * 0.42f),
                radius = horizonY * 0.55f
            )
            drawCircle(Color(0xFFFFF5CC), horizonY * 0.14f, Offset(w * 0.66f, horizonY * 0.42f))
            drawMountainRange(horizonY, w, skyShift * 0.3f, horizonY * 0.56f, Color(0xFF0E2920), 6)
            drawMountainRange(horizonY, w, skyShift * 0.7f, horizonY * 0.34f, Color(0xFF091B14), 10)
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, primaryAccent.copy(alpha = 0.22f)),
                    startY = horizonY * 0.68f,
                    endY = horizonY + 8f
                ),
                topLeft = Offset(0f, horizonY * 0.68f),
                size = Size(w, horizonY * 0.35f)
            )
        }

        else -> {
            val drawW = w * 1.25f
            val shiftPx = ((skyShift * w * 0.45f) % drawW)
            drawImage(
                bgDesertMesa,
                dstOffset = IntOffset((-shiftPx).roundToInt(), 0),
                dstSize = IntSize(drawW.roundToInt(), (horizonY + 18f).roundToInt()),
                colorFilter = ColorFilter.tint(Color(0xFF9C1616).copy(alpha = 0.52f), BlendMode.Multiply)
            )
            drawImage(
                bgDesertMesa,
                dstOffset = IntOffset((drawW - shiftPx).roundToInt(), 0),
                dstSize = IntSize(drawW.roundToInt(), (horizonY + 18f).roundToInt()),
                colorFilter = ColorFilter.tint(Color(0xFF9C1616).copy(alpha = 0.52f), BlendMode.Multiply)
            )
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, secondaryAccent.copy(alpha = 0.38f)),
                    startY = horizonY * 0.55f,
                    endY = horizonY + 10f
                ),
                topLeft = Offset(0f, horizonY * 0.55f),
                size = Size(w, horizonY * 0.5f)
            )
            if (((elapsed * 2.3f).toInt() % 11) == 0 && (elapsed % 0.4f) < 0.09f) {
                val lx = w * 0.25f + (elapsed.toInt() % 3) * w * 0.22f
                drawLine(Color(0xFFFFD88A), Offset(lx, 0f), Offset(lx - 26f, horizonY * 0.45f), 4f)
                drawLine(Color(0xFFFFD88A), Offset(lx - 26f, horizonY * 0.45f), Offset(lx + 18f, horizonY * 0.85f), 2.6f)
            }
        }
    }
}

private fun DrawScope.drawMountainRange(
    horizonY: Float, w: Float, shift: Float, amp: Float, color: Color, peaks: Int
) {
    val path = Path().apply {
        moveTo(0f, horizonY + 6f)
        val steps = peaks * 2
        for (i in 0..steps) {
            val px = (i.toFloat() / steps) * w
            val wave = abs(sin((i + shift * 8f) * 1.15f))
            lineTo(px, horizonY - wave * amp - amp * 0.14f)
        }
        lineTo(w, horizonY + 6f)
        close()
    }
    drawPath(path, color = color)
}

private fun DrawScope.drawTrapezoid(
    x1: Float, y1: Float, halfW1: Float,
    x2: Float, y2: Float, halfW2: Float,
    color: Color
) {
    val path = Path().apply {
        moveTo(x1 - halfW1, y1 + 1f)
        lineTo(x1 + halfW1, y1 + 1f)
        lineTo(x2 + halfW2, y2 - 0.5f)
        lineTo(x2 - halfW2, y2 - 0.5f)
        close()
    }
    drawPath(path, color = color)
}

private fun DrawScope.drawProp(
    prop: RoadProp,
    segX: Float,
    segY: Float,
    segW: Float,
    fog: Float,
    elapsed: Float,
    primaryAccent: Color,
    secondaryAccent: Color
) {
    val px = segX + prop.offset * segW
    val s = (segW * 0.25f * prop.scale).coerceIn(3f, 270f)
    val alpha = (1f - fog * 0.72f).coerceIn(0.16f, 1f)

    when (prop.kind) {
        PropKind.CHEVRON_LEFT, PropKind.CHEVRON_RIGHT -> {
            val dir = if (prop.kind == PropKind.CHEVRON_RIGHT) 1f else -1f
            val signW = s * 0.88f
            val signH = s * 0.68f
            val col = if (prop.variant % 2 == 0) primaryAccent else secondaryAccent
            drawRect(Color(0xFF1E2430).copy(alpha = alpha), Offset(px - s * 0.08f, segY - s * 1.15f), Size(s * 0.16f, s * 1.15f))
            drawRoundRect(
                color = Color(0xFF0D0A14).copy(alpha = 0.94f * alpha),
                topLeft = Offset(px - signW * 0.5f, segY - s * 1.44f),
                size = Size(signW, signH),
                cornerRadius = CornerRadius(s * 0.08f)
            )
            drawRoundRect(
                color = col.copy(alpha = alpha * 0.6f),
                topLeft = Offset(px - signW * 0.5f, segY - s * 1.44f),
                size = Size(signW, signH),
                cornerRadius = CornerRadius(s * 0.08f),
                style = Stroke(width = (s * 0.045f).coerceAtLeast(1f))
            )
            val chev = Path().apply {
                moveTo(px - dir * signW * 0.18f, segY - s * 1.35f)
                lineTo(px + dir * signW * 0.20f, segY - s * 1.10f)
                lineTo(px - dir * signW * 0.18f, segY - s * 0.85f)
            }
            drawPath(chev, color = col.copy(alpha = alpha), style = Stroke(width = (s * 0.11f).coerceAtLeast(1.5f), cap = StrokeCap.Round))
        }

        PropKind.STREET_LAMP -> {
            val poleH = s * 2.65f
            drawRect(Color(0xFF282E3B).copy(alpha = alpha), Offset(px - s * 0.05f, segY - poleH), Size(s * 0.1f, poleH))
            val armDir = if (prop.offset < 0f) 1f else -1f
            drawLine(Color(0xFF282E3B).copy(alpha = alpha), Offset(px, segY - poleH), Offset(px + armDir * s * 0.6f, segY - poleH + s * 0.08f), (s * 0.08f).coerceAtLeast(1f))
            val lampCol = if (prop.variant == 0) primaryAccent else secondaryAccent
            drawCircle(lampCol.copy(alpha = alpha * 0.28f), (s * 0.44f).coerceAtLeast(3f), Offset(px + armDir * s * 0.6f, segY - poleH + s * 0.14f))
            drawCircle(lampCol.copy(alpha = alpha * 0.95f), (s * 0.16f).coerceAtLeast(2f), Offset(px + armDir * s * 0.6f, segY - poleH + s * 0.14f))
        }

        PropKind.NEON_TOWER -> {
            val tw = s * 1.3f
            val th = s * 4.4f
            val flicker = if (sin(elapsed * 14f + prop.variant * 3f) > -0.7f) 1f else 0.55f
            val col = if (prop.variant % 2 == 0) primaryAccent else secondaryAccent
            drawRect(Color(0xFF14111F).copy(alpha = alpha), Offset(px - tw * 0.5f, segY - th), Size(tw, th))
            // Lit window grid
            for (row in 1..4) {
                drawRect(
                    color = col.copy(alpha = alpha * 0.18f),
                    topLeft = Offset(px - tw * 0.38f, segY - th * (row * 0.2f)),
                    size = Size(tw * 0.76f, th * 0.05f)
                )
            }
            // Glowing vertical neon sign
            drawRect(
                color = col.copy(alpha = alpha * flicker),
                topLeft = Offset(px - tw * 0.28f, segY - th * 0.88f),
                size = Size(tw * 0.56f, th * 0.68f),
                style = Stroke(width = (s * 0.08f).coerceAtLeast(1.5f))
            )
            for (k in 0..2) {
                drawRect(
                    color = col.copy(alpha = alpha * flicker * 0.85f),
                    topLeft = Offset(px - tw * 0.16f, segY - th * (0.78f - k * 0.2f)),
                    size = Size(tw * 0.32f, th * 0.08f)
                )
            }
        }

        PropKind.HOLOBILLBOARD -> {
            val bw = s * 1.9f
            val bh = s * 1.08f
            drawRect(Color(0xFF201D2D).copy(alpha = alpha), Offset(px - s * 0.08f, segY - s * 2.2f), Size(s * 0.16f, s * 2.2f))
            drawRoundRect(
                color = primaryAccent.copy(alpha = 0.34f * alpha),
                topLeft = Offset(px - bw * 0.5f, segY - s * 3.1f),
                size = Size(bw, bh),
                cornerRadius = CornerRadius(s * 0.1f)
            )
            drawRoundRect(
                color = secondaryAccent.copy(alpha = 0.9f * alpha),
                topLeft = Offset(px - bw * 0.5f, segY - s * 3.1f),
                size = Size(bw, bh),
                cornerRadius = CornerRadius(s * 0.1f),
                style = Stroke(width = (s * 0.075f).coerceAtLeast(1.5f))
            )
            drawLine(
                color = Color.White.copy(alpha = 0.55f * alpha),
                start = Offset(px - bw * 0.32f, segY - s * 2.55f),
                end = Offset(px + bw * 0.32f, segY - s * 2.55f),
                strokeWidth = (s * 0.12f).coerceAtLeast(1.5f)
            )
        }

        PropKind.CYBER_ARCH -> {
            val span = segW * 2.48f
            val archH = (segW * 0.98f).coerceIn(12f, 340f)
            val col = when (prop.variant) {
                0 -> primaryAccent
                1 -> secondaryAccent
                else -> Color(0xFFFF3820)
            }
            val thick = (span * 0.042f).coerceAtLeast(2f)
            val arch = Path().apply {
                moveTo(segX - span * 0.5f, segY)
                lineTo(segX - span * 0.5f, segY - archH * 0.72f)
                lineTo(segX - span * 0.36f, segY - archH)
                lineTo(segX + span * 0.36f, segY - archH)
                lineTo(segX + span * 0.5f, segY - archH * 0.72f)
                lineTo(segX + span * 0.5f, segY)
            }
            drawPath(arch, color = col.copy(alpha = alpha * 0.85f), style = Stroke(width = thick, cap = StrokeCap.Round))
            drawPath(arch, color = Color.White.copy(alpha = alpha * 0.45f), style = Stroke(width = thick * 0.35f, cap = StrokeCap.Round))
        }

        PropKind.TORII_GATE -> {
            val gateSpan = segW * 2.35f
            val gateH = (segW * 0.96f).coerceIn(10f, 330f)
            val pillarW = (gateSpan * 0.055f).coerceAtLeast(2f)
            val vermilion = (if (prop.variant == 1) Color(0xFF288B68) else Color(0xFFD92638)).copy(alpha = alpha)
            drawRect(vermilion, Offset(segX - gateSpan * 0.46f, segY - gateH), Size(pillarW, gateH))
            drawRect(vermilion, Offset(segX + gateSpan * 0.46f - pillarW, segY - gateH), Size(pillarW, gateH))
            drawRect(vermilion, Offset(segX - gateSpan * 0.52f, segY - gateH * 0.78f), Size(gateSpan * 1.04f, pillarW * 1.1f))
            drawRect(vermilion, Offset(segX - gateSpan * 0.58f, segY - gateH * 1.02f), Size(gateSpan * 1.16f, pillarW * 1.45f))
            drawRect(Color(0xFF1A1014).copy(alpha = alpha), Offset(segX - gateSpan * 0.58f, segY - gateH * 1.06f), Size(gateSpan * 1.16f, pillarW * 0.55f))
        }

        PropKind.SAKURA_TREE -> {
            val trunkH = s * 1.95f
            drawRect(Color(0xFF3E2622).copy(alpha = alpha), Offset(px - s * 0.16f, segY - trunkH), Size(s * 0.32f, trunkH))
            drawCircle(Color(0xFFFFA8CE).copy(alpha = alpha), s * 1.18f, Offset(px, segY - trunkH * 1.15f))
            drawCircle(Color(0xFFFFD6E9).copy(alpha = alpha * 0.92f), s * 0.78f, Offset(px - s * 0.48f, segY - trunkH * 1.32f))
            drawCircle(Color(0xFFFF7BB5).copy(alpha = alpha * 0.92f), s * 0.75f, Offset(px + s * 0.52f, segY - trunkH * 1.08f))
        }

        PropKind.SAKURA_BUSH -> {
            drawOval(Color(0xFF2B422D).copy(alpha = alpha), Offset(px - s * 0.75f, segY - s * 0.55f), Size(s * 1.5f, s * 0.6f))
            drawCircle(Color(0xFFFFB6D6).copy(alpha = alpha), s * 0.25f, Offset(px - s * 0.3f, segY - s * 0.38f))
            drawCircle(Color(0xFFFF8EC2).copy(alpha = alpha), s * 0.22f, Offset(px + s * 0.28f, segY - s * 0.32f))
        }

        PropKind.LANTERN -> {
            val lh = s * 1.45f
            drawRect(Color(0xFF4A4E55).copy(alpha = alpha), Offset(px - s * 0.12f, segY - lh), Size(s * 0.24f, lh))
            val lampCol = if (prop.variant == 1) Color(0xFFFFD24C) else Color(0xFFFF6D8A)
            drawRect(lampCol.copy(alpha = alpha), Offset(px - s * 0.2f, segY - lh * 1.2f), Size(s * 0.4f, s * 0.34f))
            drawCircle(lampCol.copy(alpha = alpha * 0.36f), s * 0.68f, Offset(px, segY - lh * 1.02f))
        }

        PropKind.PINE_SPIRIT -> {
            drawRect(Color(0xFF2B1C16).copy(alpha = alpha), Offset(px - s * 0.15f, segY - s * 1.0f), Size(s * 0.3f, s * 1.0f))
            for (t in 0..3) {
                val baseY = segY - s * (0.7f + t * 0.62f)
                val half = s * (1.22f - t * 0.22f)
                val tri = Path().apply {
                    moveTo(px - half, baseY)
                    lineTo(px + half, baseY)
                    lineTo(px, baseY - s * 1.12f)
                    close()
                }
                drawPath(tri, color = (if (t % 2 == 0) Color(0xFF0F3D2D) else Color(0xFF1A6348)).copy(alpha = alpha))
            }
        }

        PropKind.SPIRIT_WISP -> {
            val bob = sin(elapsed * 4.5f + prop.variant * 2.1f) * s * 0.22f
            val wy = segY - s * 1.2f + bob
            val col = if (prop.variant % 2 == 0) primaryAccent else secondaryAccent
            drawCircle(col.copy(alpha = alpha * 0.32f), s * 0.55f, Offset(px, wy))
            drawCircle(Color.White.copy(alpha = alpha * 0.9f), s * 0.18f, Offset(px, wy))
        }

        PropKind.LAVA_SPIRE -> {
            val sh = s * 3.2f
            val path = Path().apply {
                moveTo(px - s * 0.85f, segY)
                lineTo(px + s * 0.72f, segY)
                lineTo(px + s * 0.16f, segY - sh)
                lineTo(px - s * 0.32f, segY - sh * 0.72f)
                close()
            }
            drawPath(path, color = Color(0xFF230E10).copy(alpha = alpha))
            drawLine(secondaryAccent.copy(alpha = alpha * 0.9f), Offset(px - s * 0.05f, segY - sh * 0.1f), Offset(px + s * 0.08f, segY - sh * 0.88f), (s * 0.10f).coerceAtLeast(1.4f))
        }

        PropKind.LAVA_POOL -> {
            drawOval(Color(0xFFFF4D00).copy(alpha = alpha * 0.72f), Offset(px - s * 0.95f, segY - s * 0.16f), Size(s * 1.9f, s * 0.32f))
            drawOval(Color(0xFFFFD054).copy(alpha = alpha * 0.8f), Offset(px - s * 0.45f, segY - s * 0.08f), Size(s * 0.9f, s * 0.16f))
        }

        PropKind.HAZARD_BEACON -> {
            val bh = s * 1.25f
            val blink = if (sin(elapsed * 10f + prop.variant * 3f) > 0f) 1f else 0.3f
            drawRect(Color(0xFF26181A).copy(alpha = alpha), Offset(px - s * 0.1f, segY - bh), Size(s * 0.2f, bh))
            drawCircle(Color(0xFFFF3B1F).copy(alpha = alpha * blink * 0.45f), s * 0.48f, Offset(px, segY - bh))
            drawCircle(Color(0xFFFFAE24).copy(alpha = alpha * blink), s * 0.16f, Offset(px, segY - bh))
        }
    }
}

private fun DrawScope.drawGantryArch(
    segX: Float, segY: Float, segW: Float,
    isFinish: Boolean, isStart: Boolean, elapsed: Float
) {
    val span = segW * 2.38f
    val archH = (segW * 0.98f).coerceIn(14f, 340f)
    val colW = (span * 0.055f).coerceAtLeast(2.5f)
    val accent = when {
        isFinish -> Color(0xFFFFD24C)
        isStart -> Color(0xFFFF2438)
        else -> Color(0xFF00E5FF)
    }
    val pulse = 0.78f + 0.22f * sin(elapsed * 8f)

    drawRect(Color(0xFF1A131E), Offset(segX - span * 0.5f, segY - archH), Size(colW, archH))
    drawRect(Color(0xFF1A131E), Offset(segX + span * 0.5f - colW, segY - archH), Size(colW, archH))
    val bannerH = (archH * 0.28f).coerceAtLeast(5f)
    drawRect(Color(0xFF120C16), Offset(segX - span * 0.52f, segY - archH), Size(span * 1.04f, bannerH))
    drawRect(
        color = accent.copy(alpha = pulse),
        topLeft = Offset(segX - span * 0.52f, segY - archH),
        size = Size(span * 1.04f, bannerH),
        style = Stroke(width = (colW * 0.35f).coerceAtLeast(1.5f))
    )
    if (isFinish || isStart) {
        val cells = 12
        val cellW = span / cells
        for (c in 0 until cells) {
            if (c % 2 == 0) {
                drawRect(
                    Color.White.copy(alpha = 0.9f),
                    Offset(segX - span * 0.5f + c * cellW, segY - archH + bannerH * 0.18f),
                    Size(cellW, bannerH * 0.64f)
                )
            }
        }
    }
}
