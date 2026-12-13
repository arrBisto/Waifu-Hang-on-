package com.example.physics

import com.example.data.BikeComputedStats
import com.example.data.RaceBannerType
import com.example.data.RaceHudState
import com.example.data.RaceResultSummary
import com.example.data.StageSpec
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

enum class ParticleKind {
    SPARK,
    SMOKE,
    FLAME,
    WEATHER_RAIN,
    WEATHER_PETAL,
    WEATHER_SPORE,
    WEATHER_EMBER
}

data class Particle(
    var x: Float, // normalized screen [0..1]
    var y: Float, // normalized screen [0..1]
    var vx: Float,
    var vy: Float,
    var life: Float,
    var maxLife: Float,
    var size: Float,
    var colorArgb: Long,
    var kind: ParticleKind
)

data class AfterimageGhost(
    val x: Float,
    val y: Float,
    val leanStage: Int,
    val mirror: Boolean,
    var alpha: Float
)

data class RivalBike(
    var z: Float,
    var laneX: Float, // [-0.75..0.75]
    var targetLaneX: Float,
    var speedUnits: Float,
    val tintArgb: Long,
    var passed: Boolean = false
)

data class RaceInput(
    val steerAxis: Float = 0f, // [-1..1] combined gyro + touch
    val throttle: Boolean = false,
    val brake: Boolean = false,
    val drift: Boolean = false,
    val nos: Boolean = false
)

/**
 * Pure Kotlin decoupled simulation core for Waifu Hang-On.
 * Designed to tick smoothly at 60Hz, 90Hz, or 120Hz (ROG Phone 5s) via clamped dt.
 */
class RaceEngine(
    val stage: StageSpec,
    val stats: BikeComputedStats,
    val highScoreInitial: Long,
    val onCheckpoint: () -> Unit = {},
    val onCrash: () -> Unit = {},
    val onNosIgnite: () -> Unit = {},
    val onStageClear: () -> Unit = {}
) {
    val segments: List<RoadSegment> = TrackBuilder.buildTrack(stage)
    private val finishZ: Float = stage.lengthSegs * TrackBuilder.SEGMENT_LENGTH

    // Projection constants (Jake Gordon / OutRun)
    val cameraHeight: Float = 1080f
    val cameraDepthBase: Float = 0.84f
    var cameraDepth: Float = cameraDepthBase

    // Player physics state
    var playerZ: Float = 0f
        private set
    var playerX: Float = 0f // [-1..1] road width, >|1| = off-road
        private set
    var speedMph: Float = 0f
        private set
    var peakSpeedMph: Float = 0f
        private set
    var lean: Float = 0f // continuous [-1..1]
        private set
    var leanStage: Int = 1 // 1..4
        private set
    var isDrifting: Boolean = false
        private set
    var isBraking: Boolean = false
        private set
    var isNosActive: Boolean = false
        private set
    private var prevNosActive: Boolean = false
    var lightsOn: Boolean = true
    var nosMeter: Float = 0.65f
        private set
    var shieldMeter: Float = 1.0f
        private set
    var rpmRatio: Float = 0.08f
        private set
    var gear: Int = 1
        private set

    // Race progression state
    var timeRemaining: Float = stage.timeLimit.toFloat()
        private set
    var elapsedSec: Float = 0f
        private set
    var score: Long = 0L
        private set
    var position: Int = 8
        private set
    var crashCount: Int = 0
        private set
    var comboCount: Int = 0
        private set
    var passedCheckpoints: Int = 0
        private set
    private val triggeredCheckpoints = HashSet<Int>()

    var finished: Boolean = false
        private set
    var gameOver: Boolean = false
        private set
    var paused: Boolean = false

    // Juice & VFX state
    var screenShake: Float = 0f
        private set
    var crashVignette: Float = 0f
        private set
    var checkpointFlash: Float = 0f
        private set
    var nosSquash: Float = 1f
        private set
    var bannerType: RaceBannerType = RaceBannerType.NONE
        private set
    var bannerText: String = ""
        private set
    private var bannerTimer: Float = 0f
    private var invulnTimer: Float = 0f
    private var overLeanTimer: Float = 0f
    private var ghostSpawnTimer: Float = 0f

    val checkpointPositions: List<Float> = segments
        .filter { it.isCheckpoint }
        .map { it.index.toFloat() / stage.lengthSegs.toFloat() }

    val particles = ArrayList<Particle>(180)
    val ghosts = ArrayList<AfterimageGhost>(8)
    val rivals = ArrayList<RivalBike>(14)

    init {
        spawnInitialRivals()
        seedWeatherParticles(42)
    }

    private fun spawnInitialRivals() {
        val tints = listOf(0xFF00E5FFL, 0xFFFF68B4L, 0xFFFFB020L, 0xFF2BFF9EL, 0xFFA266FFL)
        val count = 28
        val spacing = finishZ / (count + 1)
        for (i in 0 until count) {
            val lane = when (i % 3) {
                0 -> -0.52f
                1 -> 0.52f
                else -> 0.0f
            }
            rivals.add(
                RivalBike(
                    z = spacing * (i + 0.65f) + 950f,
                    laneX = lane,
                    targetLaneX = lane,
                    speedUnits = (76f + (i % 4) * 14f) * 32f,
                    tintArgb = tints[i % tints.size]
                )
            )
        }
    }

    private fun seedWeatherParticles(count: Int) {
        val kind = when (stage.theme) {
            "CYBER" -> ParticleKind.WEATHER_RAIN
            "CHERRY" -> ParticleKind.WEATHER_PETAL
            "FOREST" -> ParticleKind.WEATHER_SPORE
            else -> ParticleKind.WEATHER_EMBER
        }
        val color = when (kind) {
            ParticleKind.WEATHER_RAIN -> 0x999EE8FFL
            ParticleKind.WEATHER_PETAL -> 0xCCFFB3D9L
            ParticleKind.WEATHER_SPORE -> 0xBB6DFFBCL
            else -> 0xDDFF7B24L
        }
        repeat(count) {
            particles.add(
                Particle(
                    x = Random.nextFloat(),
                    y = Random.nextFloat(),
                    vx = when (kind) {
                        ParticleKind.WEATHER_RAIN -> -0.18f
                        ParticleKind.WEATHER_PETAL -> -0.09f - Random.nextFloat() * 0.07f
                        ParticleKind.WEATHER_SPORE -> (Random.nextFloat() - 0.5f) * 0.04f
                        else -> (Random.nextFloat() - 0.5f) * 0.06f
                    },
                    vy = when (kind) {
                        ParticleKind.WEATHER_RAIN -> 1.35f + Random.nextFloat() * 0.45f
                        ParticleKind.WEATHER_PETAL -> 0.22f + Random.nextFloat() * 0.14f
                        ParticleKind.WEATHER_SPORE -> -0.06f - Random.nextFloat() * 0.06f
                        else -> -0.25f - Random.nextFloat() * 0.25f
                    },
                    life = Random.nextFloat() * 2f + 1f,
                    maxLife = 3f,
                    size = when (kind) {
                        ParticleKind.WEATHER_RAIN -> 18f
                        ParticleKind.WEATHER_PETAL -> 5.5f + Random.nextFloat() * 3.5f
                        else -> 3.0f + Random.nextFloat() * 3.0f
                    },
                    colorArgb = color,
                    kind = kind
                )
            )
        }
    }

    fun toggleLights() {
        lightsOn = !lightsOn
    }

    fun step(rawDt: Float, input: RaceInput, maxParticles: Int) {
        if (paused) return
        val dt = rawDt.coerceIn(0.001f, 0.05f)

        // Decay screen VFX even on finish/gameover
        screenShake = (screenShake - dt * 2.8f).coerceAtLeast(0f)
        crashVignette = (crashVignette - dt * 1.9f).coerceAtLeast(0f)
        checkpointFlash = (checkpointFlash - dt * 2.3f).coerceAtLeast(0f)
        invulnTimer = (invulnTimer - dt).coerceAtLeast(0f)
        if (bannerTimer > 0f) {
            bannerTimer -= dt
            if (bannerTimer <= 0f) {
                bannerType = RaceBannerType.NONE
                bannerText = ""
            }
        }

        if (finished || gameOver) {
            // Smooth coast down after finish
            speedMph = (speedMph - 62f * dt).coerceAtLeast(0f)
            playerZ = (playerZ + mphToWorldUnits(speedMph) * dt)
                .coerceAtMost((segments.size - 12) * TrackBuilder.SEGMENT_LENGTH)
            updateParticles(dt, maxParticles)
            return
        }

        elapsedSec += dt
        timeRemaining = (timeRemaining - dt).coerceAtLeast(0f)
        if (timeRemaining <= 0f) {
            gameOver = true
            return
        }

        val currentSeg = findSegment(playerZ)
        val speedNorm = (speedMph / stats.topSpeedMph).coerceIn(0f, 1.35f)

        // NOS overdrive logic
        isNosActive = input.nos && nosMeter > 0.02f && (input.throttle || speedMph > 40f)
        if (isNosActive && !prevNosActive) {
            onNosIgnite()
            showBanner(RaceBannerType.OVERDRIVE, "OVERDRIVE!", 0.7f)
            screenShake = maxOf(screenShake, 0.35f)
        }
        prevNosActive = isNosActive

        if (isNosActive) {
            nosMeter = (nosMeter - dt * 0.28f).coerceAtLeast(0f)
            cameraDepth += ((cameraDepthBase * 0.76f) - cameraDepth) * (dt * 7f).coerceAtMost(1f)
            nosSquash += (1.06f - nosSquash) * (dt * 12f).coerceAtMost(1f)
        } else {
            nosMeter = (nosMeter + dt * 0.025f * stats.nosChargeRate).coerceAtMost(1f)
            cameraDepth += (cameraDepthBase - cameraDepth) * (dt * 5f).coerceAtMost(1f)
            nosSquash += (1.0f - nosSquash) * (dt * 8f).coerceAtMost(1f)
        }

        // Top speed & acceleration
        val nosTopBonus = if (isNosActive) stats.topSpeedMph * (0.24f * stats.nosPower) else 0f
        val effectiveTopSpeed = stats.topSpeedMph + nosTopBonus
        val accelBase = 58f * stats.acceleration * (if (isNosActive) 2.05f else 1.0f)

        isDrifting = input.drift && speedMph > 55f && abs(input.steerAxis) > 0.14f
        isBraking = input.brake && speedMph > 15f

        when {
            input.throttle || isNosActive -> {
                val powerFalloff = (1.15f - (speedMph / effectiveTopSpeed) * stats.aeroDragFactor * 0.72f)
                    .coerceAtLeast(0.18f)
                speedMph += accelBase * powerFalloff * dt
            }
            input.brake -> {
                speedMph -= 135f * dt
            }
            else -> {
                // Natural coasting drag
                speedMph -= (24f + speedMph * 0.18f) * dt
            }
        }

        if (input.brake && !isNosActive) {
            speedMph -= 90f * dt
        }

        // Drift shaves a tiny bit of speed but boosts NOS charge dramatically!
        if (isDrifting) {
            speedMph -= 12f * dt
            nosMeter = (nosMeter + dt * 0.17f * stats.nosChargeRate).coerceAtMost(1f)
            score += (160f * dt * (1f + comboCount * 0.1f)).toLong()
        }

        // Off-road drag
        val isOffRoad = abs(playerX) > 1.02f
        if (isOffRoad && speedMph > stats.topSpeedMph * 0.44f) {
            speedMph -= 95f * dt
            if (speedMph > 80f) screenShake = maxOf(screenShake, 0.18f)
        }

        speedMph = speedMph.coerceIn(0f, effectiveTopSpeed)
        if (speedMph > peakSpeedMph) peakSpeedMph = speedMph

        // Advance down the track
        playerZ += mphToWorldUnits(speedMph) * dt

        // Continuous rider lean mapped to [-1..1] -> 4 discrete sprites
        val targetLean = (input.steerAxis * (if (isDrifting) 1.2f else 1.0f)).coerceIn(-1f, 1f)
        lean += (targetLean - lean) * (dt * (if (isDrifting) 10.5f else 8.2f)).coerceAtMost(1f)
        val absLean = abs(lean)
        leanStage = when {
            absLean < 0.15f -> 1 // STRAIGHT
            absLean < 0.45f -> 2 // SLIGHT LEAN
            absLean < 0.75f -> 3 // DEEP LEAN
            else -> 4            // FULL KNEE-DOWN (max grip + sparks!)
        }

        // Steering + centrifugal force on curves
        val gripFactor = if (isDrifting) stats.grip * 0.88f else stats.grip
        val turnRate = (1.58f + (if (isDrifting) 0.52f else 0f)) * (0.45f + speedNorm * 0.65f)
        val steeringDx = lean * turnRate * dt
        val centrifugalDx = -currentSeg.curve * speedNorm * speedNorm * (0.31f / gripFactor.coerceAtLeast(0.7f)) * dt

        playerX = (playerX + steeringDx + centrifugalDx).coerceIn(-1.72f, 1.72f)

        // Subtle knee-down reward (max grip + sparks + NOS trickle)
        if (leanStage == 4 && speedMph > 95f && !isOffRoad) {
            nosMeter = (nosMeter + dt * 0.045f * stats.nosChargeRate).coerceAtMost(1f)
            score += (95f * dt).toLong()
        }

        // Over-lean past grip at extreme speed while drifting into tight curve can trigger a wipeout
        if (absLean > 0.94f && isDrifting && speedMph > stats.topSpeedMph * 0.96f && abs(currentSeg.curve) > 3.6f / stats.grip) {
            overLeanTimer += dt
            if (overLeanTimer > 1.35f) {
                triggerCrash("OVER-LEAN WIPEOUT!")
                overLeanTimer = 0f
            }
        } else {
            overLeanTimer = (overLeanTimer - dt * 2f).coerceAtLeast(0f)
        }

        // Extreme guardrail hit at high speed
        if (abs(playerX) > 1.66f && speedMph > 130f) {
            triggerCrash("GUARDRAIL HIT!")
            playerX = playerX.coerceIn(-1.2f, 1.2f)
        }

        // Gear & RPM calculation
        val topGearSpeed = stats.topSpeedMph.coerceAtLeast(180f)
        val gNorm = (speedMph / topGearSpeed).coerceIn(0f, 1.15f)
        gear = when {
            speedMph < 38f -> 1
            speedMph < 74f -> 2
            speedMph < 110f -> 3
            speedMph < 146f -> 4
            speedMph < 182f -> 5
            else -> 6
        }
        val gearFloor = (gear - 1) / 6f
        rpmRatio = (((gNorm - gearFloor) * 6f).coerceIn(0.18f, 1.0f) * (if (isNosActive) 1.08f else 1f))
            .coerceIn(0.08f, 1.08f)

        // Shield slowly recharges when riding cleanly
        shieldMeter = (shieldMeter + dt * 0.045f).coerceAtMost(1f)

        // Score from high-speed riding
        score += (speedMph * dt * 2.4f).toLong()

        // Update rival bikes & check collisions / overtakes
        updateRivals(dt)

        // Checkpoints & finish gantry
        val segIndex = (playerZ / TrackBuilder.SEGMENT_LENGTH).toInt()
        for (i in (segIndex - 2).coerceAtLeast(0)..segIndex.coerceAtMost(segments.lastIndex)) {
            val seg = segments[i]
            if (seg.isCheckpoint && i !in triggeredCheckpoints) {
                triggeredCheckpoints.add(i)
                passedCheckpoints++
                val bonusTime = 18f
                timeRemaining += bonusTime
                score += 2500L
                checkpointFlash = 0.85f
                showBanner(RaceBannerType.CHECKPOINT, "CHECKPOINT +18s", 1.6f)
                onCheckpoint()
            }
            if (seg.isFinish && !finished) {
                finished = true
                score += (timeRemaining * 400f).toLong() + (if (position == 1) 5000L else 0L)
                checkpointFlash = 1.0f
                showBanner(RaceBannerType.CHECKPOINT, "STAGE CLEAR!", 2.5f)
                onStageClear()
                break
            }
        }

        // Spawn sparks, tire smoke, exhaust flame & NOS afterimage ghosts
        spawnBikeVfx(dt, maxParticles)
        updateParticles(dt, maxParticles)
    }

    private fun updateRivals(dt: Float) {
        var bikesAhead = 0
        for (r in rivals) {
            r.z += r.speedUnits * dt
            if (abs(r.laneX - r.targetLaneX) < 0.03f) {
                if (Random.nextFloat() < dt * 0.4f) {
                    r.targetLaneX = (Random.nextFloat() * 1.4f - 0.7f)
                }
            } else {
                r.laneX += (r.targetLaneX - r.laneX) * (dt * 1.2f).coerceAtMost(1f)
            }

            if (r.z > playerZ) {
                bikesAhead++
            } else if (!r.passed) {
                r.passed = true
                comboCount++
                score += 1200L + comboCount * 150L
            }

            // Simple collision box in pseudo-3D road space
            val dz = abs(r.z - playerZ)
            val dx = abs(r.laneX - playerX)
            if (dz < 140f && dx < 0.25f && speedMph > 65f) {
                if (invulnTimer <= 0f) {
                    triggerCrash("BIKE COLLISION!")
                    // Push bike aside cleanly
                    r.z += 280f
                }
            }
        }
        position = (1 + (bikesAhead * 7) / rivals.size.coerceAtLeast(1)).coerceIn(1, 8)
    }

    private fun triggerCrash(label: String) {
        if (invulnTimer > 0f) return
        invulnTimer = 1.35f
        crashCount++
        comboCount = 0
        val dmgMitigation = if (shieldMeter > 0.35f) 0.55f else 1f
        shieldMeter = (shieldMeter - 0.42f).coerceAtLeast(0.15f)
        speedMph *= (0.46f + (1f - dmgMitigation) * 0.22f)
        timeRemaining = (timeRemaining - 2.5f * dmgMitigation).coerceAtLeast(0.5f)
        screenShake = 1.0f
        crashVignette = 0.9f
        showBanner(RaceBannerType.WIPEOUT, label, 1.15f)
        onCrash()
    }

    private fun spawnBikeVfx(dt: Float, maxParticles: Int) {
        val riderScreenX = 0.5f + lean * 0.025f
        val wheelY = 0.725f

        // Knee-down & drift sparks
        if ((leanStage == 4 || isDrifting) && speedMph > 75f && particles.size < maxParticles) {
            val side = if (lean >= 0f) 1f else -1f
            val sparkCount = if (leanStage == 4) 3 else 1
            repeat(sparkCount) {
                particles.add(
                    Particle(
                        x = riderScreenX + side * (0.04f + Random.nextFloat() * 0.03f),
                        y = wheelY + Random.nextFloat() * 0.018f,
                        vx = -side * (0.15f + Random.nextFloat() * 0.35f),
                        vy = -(0.12f + Random.nextFloat() * 0.28f),
                        life = 0.22f + Random.nextFloat() * 0.16f,
                        maxLife = 0.38f,
                        size = 3.5f + Random.nextFloat() * 3.5f,
                        colorArgb = if (Random.nextBoolean()) 0xFFFFE066L else 0xFFFF5E1AL,
                        kind = ParticleKind.SPARK
                    )
                )
            }
        }

        // Tire drift smoke
        if (isDrifting && particles.size < maxParticles) {
            particles.add(
                Particle(
                    x = riderScreenX + (Random.nextFloat() - 0.5f) * 0.05f,
                    y = wheelY + 0.015f,
                    vx = -lean * 0.18f + (Random.nextFloat() - 0.5f) * 0.08f,
                    vy = -0.06f - Random.nextFloat() * 0.06f,
                    life = 0.45f,
                    maxLife = 0.45f,
                    size = 10f + Random.nextFloat() * 9f,
                    colorArgb = 0x88E5DEE4L,
                    kind = ParticleKind.SMOKE
                )
            )
        }

        // Exhaust flame during NOS or redline
        if ((isNosActive || rpmRatio > 0.88f) && particles.size < maxParticles) {
            particles.add(
                Particle(
                    x = riderScreenX + 0.025f,
                    y = 0.65f,
                    vx = (Random.nextFloat() - 0.5f) * 0.04f,
                    vy = 0.22f + Random.nextFloat() * 0.2f,
                    life = 0.16f,
                    maxLife = 0.16f,
                    size = if (isNosActive) 12f else 6f,
                    colorArgb = if (isNosActive) 0xFF00F0FFL else 0xFFFF5A1FL,
                    kind = ParticleKind.FLAME
                )
            )
        }

        // NOS afterimage trail ghosts
        ghostSpawnTimer -= dt
        if (isNosActive && ghostSpawnTimer <= 0f) {
            ghostSpawnTimer = 0.065f
            ghosts.add(
                AfterimageGhost(
                    x = playerX,
                    y = 0f,
                    leanStage = leanStage,
                    mirror = lean < -0.15f,
                    alpha = 0.48f
                )
            )
            if (ghosts.size > 5) ghosts.removeAt(0)
        }
        val ghostIter = ghosts.iterator()
        while (ghostIter.hasNext()) {
            val g = ghostIter.next()
            g.alpha -= dt * 2.1f
            if (g.alpha <= 0.02f) ghostIter.remove()
        }
    }

    private fun updateParticles(dt: Float, maxParticles: Int) {
        val iter = particles.iterator()
        var weatherCount = 0
        while (iter.hasNext()) {
            val p = iter.next()
            p.x += p.vx * dt
            p.y += p.vy * dt
            if (p.kind.isWeather()) {
                weatherCount++
                if (p.x < -0.05f) p.x += 1.1f
                if (p.x > 1.05f) p.x -= 1.1f
                if (p.y > 1.05f) p.y = -0.04f
                if (p.y < -0.05f) p.y = 1.04f
            } else {
                if (p.kind == ParticleKind.SPARK) p.vy += 0.9f * dt
                p.life -= dt
                if (p.life <= 0f) iter.remove()
            }
        }
        // Trim only transient particles if low quality
        if (particles.size > maxParticles && weatherCount < maxParticles) {
            var toRemove = particles.size - maxParticles
            val trimIter = particles.iterator()
            while (trimIter.hasNext() && toRemove > 0) {
                if (!trimIter.next().kind.isWeather()) {
                    trimIter.remove()
                    toRemove--
                }
            }
        }
    }

    private fun ParticleKind.isWeather(): Boolean =
        this == ParticleKind.WEATHER_RAIN ||
            this == ParticleKind.WEATHER_PETAL ||
            this == ParticleKind.WEATHER_SPORE ||
            this == ParticleKind.WEATHER_EMBER

    private fun showBanner(type: RaceBannerType, text: String, duration: Float) {
        bannerType = type
        bannerText = text
        bannerTimer = duration
    }

    fun findSegment(z: Float): RoadSegment {
        val idx = ((z / TrackBuilder.SEGMENT_LENGTH).toInt()).coerceIn(0, segments.lastIndex)
        return segments[idx]
    }

    fun isInvulnerableBlinking(): Boolean = invulnTimer > 0f && ((invulnTimer * 16f).toInt() % 2 == 0)

    private fun mphToWorldUnits(mph: Float): Float = mph * 39.5f

    fun buildHudSnapshot(fps: Int, highScore: Long): RaceHudState = RaceHudState(
        speedMph = speedMph,
        maxSpeedMph = stats.topSpeedMph,
        rpmRatio = rpmRatio,
        gear = gear,
        lean = lean,
        leanStage = leanStage,
        isDrifting = isDrifting,
        isNosActive = isNosActive,
        lightsOn = lightsOn,
        nosMeter = nosMeter,
        shieldMeter = shieldMeter,
        timeRemaining = timeRemaining,
        elapsedSec = elapsedSec,
        score = score,
        highScore = maxOf(highScore, score),
        position = position,
        progress = (playerZ / finishZ).coerceIn(0f, 1f),
        checkpointPositions = checkpointPositions,
        passedCheckpoints = passedCheckpoints,
        fps = fps,
        paused = paused,
        finished = finished,
        gameOver = gameOver,
        banner = bannerType,
        bannerText = bannerText,
        stageCode = stage.code,
        stageName = stage.name,
        crashCount = crashCount,
        comboCount = comboCount
    )

    fun buildResultSummary(previousBest: Float?, previousHighScore: Long): RaceResultSummary {
        val cleared = finished && !gameOver
        val positionBonus = if (cleared) (9 - position) * 180 else 0
        val credits = if (cleared) {
            stage.rewardCredits + positionBonus + (passedCheckpoints * 150) + (score / 120L).toInt()
        } else {
            (passedCheckpoints * 120) + (score / 250L).toInt()
        }
        val isNewBest = cleared && (previousBest == null || elapsedSec < previousBest)
        return RaceResultSummary(
            stage = stage,
            cleared = cleared,
            score = score,
            elapsedSec = elapsedSec,
            timeRemaining = timeRemaining,
            position = position,
            creditsEarned = credits.coerceAtLeast(100),
            isNewBest = isNewBest,
            isNewHighScore = score > previousHighScore,
            maxSpeedMph = peakSpeedMph.roundToInt(),
            crashes = crashCount
        )
    }
}
