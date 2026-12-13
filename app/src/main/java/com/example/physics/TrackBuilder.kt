package com.example.physics

import com.example.data.StageSpec
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

enum class PropKind {
    NEON_TOWER,
    CHEVRON_LEFT,
    CHEVRON_RIGHT,
    TORII_GATE,
    SAKURA_TREE,
    SAKURA_BUSH,
    LANTERN,
    PINE_SPIRIT,
    SPIRIT_WISP,
    LAVA_SPIRE,
    LAVA_POOL,
    HAZARD_BEACON,
    CYBER_ARCH,
    HOLOBILLBOARD,
    STREET_LAMP
}

data class RoadProp(
    val kind: PropKind,
    /** Normalized offset relative to road half-width (-1..1 is road, <-1 or >1 is roadside) */
    val offset: Float,
    val scale: Float = 1f,
    val variant: Int = 0
)

/**
 * Single segment in the Jake Gordon / OutRun pseudo-3D road algorithm.
 */
data class RoadSegment(
    val index: Int,
    val z: Float,
    val worldY: Float,
    val curve: Float,
    val colorAlt: Boolean,
    val isCheckpoint: Boolean = false,
    val isFinish: Boolean = false,
    val isStart: Boolean = false,
    val props: List<RoadProp> = emptyList()
)

object TrackBuilder {

    const val SEGMENT_LENGTH = 200f
    const val ROAD_WIDTH = 2000f
    const val RUMBLE_SEGMENTS = 3

    fun buildTrack(stage: StageSpec): List<RoadSegment> {
        val total = stage.lengthSegs
        val segments = ArrayList<RoadSegment>(total + 160)

        var currentY = 0f
        val curveSeed = stage.id * 17 + 5

        fun nextCurveSection(segIndex: Int): Pair<Float, Float> {
            val section = segIndex / 100
            val phase = (section + stage.id) % 12
            val intensity = 1f + (stage.id - 1) * 0.22f
            return when (phase) {
                0 -> 0f to 0f
                1 -> (2.2f * intensity) to 16f
                2 -> (-3.0f * intensity) to -14f
                3 -> 0.5f to 24f
                4 -> (3.9f * intensity) to -18f
                5 -> (-1.9f * intensity) to 12f
                6 -> (-4.3f * intensity) to -22f
                7 -> (3.2f * intensity) to 26f
                8 -> 0f to -14f
                9 -> (2.8f * intensity) to 14f
                10 -> (-3.6f * intensity) to -18f
                else -> (if ((curveSeed + section) % 2 == 0) 3.7f else -3.7f) * intensity to 10f
            }
        }

        val checkpointIndices = mutableSetOf<Int>()
        var cp = stage.checkpointEvery
        while (cp < total - 180) {
            checkpointIndices.add(cp)
            cp += stage.checkpointEvery
        }

        val totalWithRunoff = total + 140
        for (i in 0 until totalWithRunoff) {
            val (rawCurve, rawSlope) = if (i < 55 || i >= total) 0f to 0f else nextCurveSection(i)
            val localT = (i % 100) / 100f
            val envelope = sin(localT * PI).toFloat().coerceIn(0f, 1f)
            val curve = rawCurve * envelope
            val hillDelta = rawSlope * sin(localT * PI * 2.0).toFloat() * 0.85f
            currentY += hillDelta
            if (i >= total) currentY *= 0.94f

            val props = ArrayList<RoadProp>(6)
            val altSide = if (i % 2 == 0) -1f else 1f

            // Glowing corner chevron signs on bends (both sides or outside)
            if (abs(curve) > 1.45f && i % 4 == 0) {
                if (curve > 0f) {
                    props.add(RoadProp(PropKind.CHEVRON_LEFT, -1.24f, 1.08f, i % 3))
                } else {
                    props.add(RoadProp(PropKind.CHEVRON_RIGHT, 1.24f, 1.08f, i % 3))
                }
            }

            // Dense, richly themed roadside scenery on BOTH sides of the track
            when (stage.theme) {
                "CYBER" -> {
                    if (i % 5 == 0) {
                        props.add(RoadProp(PropKind.STREET_LAMP, -1.26f, 1.0f, i % 2))
                        props.add(RoadProp(PropKind.STREET_LAMP, 1.26f, 1.0f, (i + 1) % 2))
                    }
                    if (i % 4 == 0) {
                        props.add(RoadProp(PropKind.NEON_TOWER, -2.05f - (i % 3) * 0.35f, 1.15f + (i % 4) * 0.22f, i % 4))
                        props.add(RoadProp(PropKind.NEON_TOWER, 2.05f + ((i + 1) % 3) * 0.35f, 1.10f + ((i + 2) % 4) * 0.22f, (i + 1) % 4))
                    }
                    if (i % 9 == 2) {
                        props.add(RoadProp(PropKind.HOLOBILLBOARD, altSide * 1.62f, 1.15f, i % 3))
                    }
                    if (i % 42 == 16 && i < total - 40 && i !in checkpointIndices) {
                        props.add(RoadProp(PropKind.CYBER_ARCH, 0f, 1.2f, i % 2))
                    }
                }

                "CHERRY" -> {
                    if (i % 3 == 0) {
                        props.add(RoadProp(PropKind.SAKURA_TREE, -1.68f - (i % 2) * 0.32f, 1.15f + (i % 3) * 0.16f, i % 3))
                        props.add(RoadProp(PropKind.SAKURA_TREE, 1.68f + ((i + 1) % 2) * 0.32f, 1.15f + ((i + 1) % 3) * 0.16f, (i + 1) % 3))
                    }
                    if (i % 4 == 1) {
                        props.add(RoadProp(PropKind.SAKURA_BUSH, -1.36f, 0.9f, i % 2))
                        props.add(RoadProp(PropKind.SAKURA_BUSH, 1.36f, 0.9f, (i + 1) % 2))
                    }
                    if (i % 6 == 3) {
                        props.add(RoadProp(PropKind.LANTERN, -1.28f, 0.95f, 0))
                        props.add(RoadProp(PropKind.LANTERN, 1.28f, 0.95f, 0))
                    }
                    if (i % 48 == 20 && i < total - 40 && i !in checkpointIndices) {
                        props.add(RoadProp(PropKind.TORII_GATE, 0f, 1.3f))
                    }
                }

                "FOREST" -> {
                    if (i % 2 == 0) {
                        props.add(RoadProp(PropKind.PINE_SPIRIT, -1.58f - (i % 3) * 0.28f, 1.22f + (i % 3) * 0.16f))
                        props.add(RoadProp(PropKind.PINE_SPIRIT, 1.58f + ((i + 1) % 3) * 0.28f, 1.20f + ((i + 1) % 3) * 0.16f))
                    }
                    if (i % 5 == 2) {
                        props.add(RoadProp(PropKind.LANTERN, -1.28f, 0.95f, 1))
                        props.add(RoadProp(PropKind.LANTERN, 1.28f, 0.95f, 1))
                    }
                    if (i % 4 == 1) {
                        props.add(RoadProp(PropKind.SPIRIT_WISP, altSide * 1.48f, 0.9f, i % 3))
                    }
                    if (i % 58 == 26 && i < total - 40 && i !in checkpointIndices) {
                        props.add(RoadProp(PropKind.TORII_GATE, 0f, 1.25f, 1))
                    }
                }

                else -> { // DEMON WASTELAND
                    if (i % 3 == 0) {
                        props.add(RoadProp(PropKind.LAVA_SPIRE, -1.72f - (i % 3) * 0.35f, 1.25f + (i % 3) * 0.22f, i % 3))
                        props.add(RoadProp(PropKind.LAVA_SPIRE, 1.72f + ((i + 1) % 3) * 0.35f, 1.22f + ((i + 2) % 3) * 0.22f, (i + 1) % 3))
                    }
                    if (i % 5 == 0) {
                        props.add(RoadProp(PropKind.LAVA_POOL, altSide * 1.52f, 1.15f, i % 2))
                    }
                    if (i % 6 == 2) {
                        props.add(RoadProp(PropKind.HAZARD_BEACON, -1.28f, 0.95f, i % 2))
                        props.add(RoadProp(PropKind.HAZARD_BEACON, 1.28f, 0.95f, (i + 1) % 2))
                    }
                    if (i % 54 == 24 && i < total - 40 && i !in checkpointIndices) {
                        props.add(RoadProp(PropKind.CYBER_ARCH, 0f, 1.22f, 2))
                    }
                }
            }

            segments.add(
                RoadSegment(
                    index = i,
                    z = i * SEGMENT_LENGTH,
                    worldY = currentY,
                    curve = curve,
                    colorAlt = (i / RUMBLE_SEGMENTS) % 2 == 0,
                    isCheckpoint = i in checkpointIndices,
                    isFinish = i == total,
                    isStart = i == 6,
                    props = props
                )
            )
        }

        return segments
    }
}
