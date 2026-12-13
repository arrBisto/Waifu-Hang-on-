package com.example.data

enum class GameScreen {
    SPLASH,
    TITLE,
    STAGE_SELECT,
    GARAGE,
    SETTINGS,
    CONTROL_EDITOR,
    RACE
}

enum class QualityLevel(val label: String, val drawDistance: Int, val maxParticles: Int) {
    LOW("LOW", 95, 40),
    MEDIUM("MED", 140, 85),
    HIGH("HIGH", 190, 140)
}

enum class SteerMode(val label: String) {
    GYRO_AND_TOUCH("GYRO + TOUCH"),
    GYRO_ONLY("GYRO"),
    TOUCH_ONLY("TOUCH")
}

enum class ControlButtonId(val defaultLabel: String) {
    LEFT("LEFT"),
    RIGHT("RIGHT"),
    THROTTLE("GAS"),
    BRAKE("BRK"),
    DRIFT("DRIFT"),
    NOS("NOS"),
    LIGHTS("LIGHTS")
}

data class RiderSpec(
    val id: String,
    val name: String,
    val title: String,
    val cost: Int,
    val gripBonus: Float,
    val nosGainBonus: Float,
    val accentHex: String,
    val description: String
)

data class BikeSpec(
    val id: String,
    val name: String,
    val cost: Int,
    val topSpeedMph: Int,
    val accel: Float,
    val handling: Float,
    val nosPower: Float,
    val accentHex: String,
    val description: String
)

data class PartSpec(
    val id: String,
    val name: String,
    val slot: String,
    val cost: Int,
    val speedBonus: Float,
    val accelBonus: Float,
    val gripBonus: Float,
    val nosBonus: Float,
    val description: String
)

data class UpgradeTrack(
    val id: String,
    val name: String,
    val maxLevel: Int,
    val baseCost: Int,
    val costStep: Int,
    val description: String
) {
    fun costForNext(currentLevel: Int): Int = baseCost + (currentLevel * costStep)
}

data class StageSpec(
    val id: Int,
    val code: String,
    val name: String,
    val theme: String,
    val lengthSegs: Int,
    val checkpointEvery: Int,
    val timeLimit: Int,
    val night: Boolean,
    val musicId: String,
    val primaryHex: String,
    val secondaryHex: String,
    val roadTint: String,
    val shoulderA: String,
    val shoulderB: String,
    val offroadA: String,
    val offroadB: String,
    val fogHex: String,
    val skyTopHex: String,
    val skyBottomHex: String,
    val unlockCost: Int,
    val rewardCredits: Int,
    val description: String
)

data class ControlButtonConfig(
    val id: ControlButtonId,
    /** Normalized center X in [0..1] */
    val x: Float,
    /** Normalized center Y in [0..1] */
    val y: Float,
    /** Normalized width relative to viewport width */
    val w: Float,
    /** Normalized height relative to viewport height */
    val h: Float,
    val opacity: Float = 0.85f,
    val visible: Boolean = true
)

data class ControlLayoutConfig(
    val buttons: Map<ControlButtonId, ControlButtonConfig>,
    val globalOpacity: Float = 0.9f,
    val layoutVersion: Int = CURRENT_LAYOUT_VERSION
) {
    companion object {
        const val CURRENT_LAYOUT_VERSION = 2

        fun defaults(): ControlLayoutConfig = ControlLayoutConfig(
            globalOpacity = 0.88f,
            layoutVersion = CURRENT_LAYOUT_VERSION,
            buttons = mapOf(
                ControlButtonId.LEFT to ControlButtonConfig(ControlButtonId.LEFT, 0.068f, 0.855f, 0.068f, 0.135f, 0.86f, true),
                ControlButtonId.RIGHT to ControlButtonConfig(ControlButtonId.RIGHT, 0.150f, 0.855f, 0.068f, 0.135f, 0.86f, true),
                ControlButtonId.LIGHTS to ControlButtonConfig(ControlButtonId.LIGHTS, 0.109f, 0.695f, 0.056f, 0.095f, 0.82f, true),
                ControlButtonId.DRIFT to ControlButtonConfig(ControlButtonId.DRIFT, 0.818f, 0.865f, 0.072f, 0.125f, 0.86f, true),
                ControlButtonId.BRAKE to ControlButtonConfig(ControlButtonId.BRAKE, 0.818f, 0.715f, 0.064f, 0.112f, 0.86f, true),
                ControlButtonId.THROTTLE to ControlButtonConfig(ControlButtonId.THROTTLE, 0.922f, 0.840f, 0.078f, 0.168f, 0.90f, true),
                ControlButtonId.NOS to ControlButtonConfig(ControlButtonId.NOS, 0.922f, 0.650f, 0.070f, 0.115f, 0.92f, true)
            )
        )
    }
}

data class GarageState(
    val credits: Int = 1800,
    val ownedRiders: Set<String> = setOf("apex_demon"),
    val ownedBikes: Set<String> = setOf("apex_07_bike"),
    val ownedParts: Set<String> = setOf("stock_exhaust"),
    val equippedRiderId: String = "apex_demon",
    val equippedBikeId: String = "apex_07_bike",
    val equippedParts: Set<String> = setOf("stock_exhaust"),
    val upgradeLevels: Map<String, Int> = mapOf(
        "engine" to 0,
        "tires" to 0,
        "aero" to 0,
        "nos" to 0,
        "lighting" to 1
    ),
    val underglowHex: Long = 0xFFFF2438L,
    val bestTimesSec: Map<Int, Float> = emptyMap(),
    val highScore: Long = 0L,
    val clearedStages: Set<Int> = emptySet()
)

data class GameSettings(
    val useKmh: Boolean = false,
    val steerMode: SteerMode = SteerMode.GYRO_AND_TOUCH,
    val gyroSensitivity: Float = 1.15f,
    val quality: QualityLevel = QualityLevel.HIGH,
    val musicVolume: Float = 0.6f,
    val engineVolume: Float = 0.75f,
    val sfxVolume: Float = 0.85f,
    val showFps: Boolean = true,
    val hapticsEnabled: Boolean = true
)

data class BikeComputedStats(
    val topSpeedMph: Float,
    val acceleration: Float,
    val grip: Float,
    val aeroDragFactor: Float,
    val nosPower: Float,
    val nosChargeRate: Float,
    val lightingLevel: Int,
    val underglowColorHex: Long
)

data class RaceResultSummary(
    val stage: StageSpec,
    val cleared: Boolean,
    val score: Long,
    val elapsedSec: Float,
    val timeRemaining: Float,
    val position: Int,
    val creditsEarned: Int,
    val isNewBest: Boolean,
    val isNewHighScore: Boolean,
    val maxSpeedMph: Int,
    val crashes: Int
)

enum class RaceBannerType {
    NONE,
    CHECKPOINT,
    WIPEOUT,
    OVERDRIVE
}

data class RaceHudState(
    val speedMph: Float = 0f,
    val maxSpeedMph: Float = 212f,
    val rpmRatio: Float = 0f,
    val gear: Int = 1,
    val lean: Float = 0f,
    val leanStage: Int = 1, // 1=straight, 2=slight, 3=deep, 4=knee-down
    val isDrifting: Boolean = false,
    val isNosActive: Boolean = false,
    val lightsOn: Boolean = true,
    val nosMeter: Float = 0.65f, // 0..1
    val shieldMeter: Float = 1.0f, // 0..1
    val timeRemaining: Float = 52f,
    val elapsedSec: Float = 0f,
    val score: Long = 0L,
    val highScore: Long = 0L,
    val position: Int = 8,
    val progress: Float = 0f,
    val checkpointPositions: List<Float> = emptyList(),
    val passedCheckpoints: Int = 0,
    val fps: Int = 60,
    val paused: Boolean = false,
    val finished: Boolean = false,
    val gameOver: Boolean = false,
    val banner: RaceBannerType = RaceBannerType.NONE,
    val bannerText: String = "",
    val stageCode: String = "STAGE 1",
    val stageName: String = "NEON CYBER",
    val crashCount: Int = 0,
    val comboCount: Int = 0
)
