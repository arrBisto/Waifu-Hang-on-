package com.example.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class GameRepository(private val context: Context) {

    val riders: List<RiderSpec> = loadRiders()
    val bikes: List<BikeSpec> = loadBikes()
    val parts: List<PartSpec> = loadParts()
    val upgrades: List<UpgradeTrack> = loadUpgrades()
    val stages: List<StageSpec> = loadStages()

    private val garageFile get() = File(context.filesDir, "garage.json")
    private val layoutFile get() = File(context.filesDir, "controlLayout.json")
    private val settingsFile get() = File(context.filesDir, "settings.json")

    private fun readAsset(path: String): String {
        return context.assets.open(path).bufferedReader().use { it.readText() }
    }

    private fun loadRiders(): List<RiderSpec> = try {
        val arr = JSONArray(readAsset("data/riders.json"))
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            RiderSpec(
                id = o.getString("id"),
                name = o.getString("name"),
                title = o.getString("title"),
                cost = o.getInt("cost"),
                gripBonus = o.getDouble("gripBonus").toFloat(),
                nosGainBonus = o.getDouble("nosGainBonus").toFloat(),
                accentHex = o.getString("accentHex"),
                description = o.getString("description")
            )
        }
    } catch (_: Exception) {
        listOf(
            RiderSpec(
                "apex_demon", "07 / DEMON", "Crimson Apex Sovereign", 0,
                0.08f, 0.12f, "#FF2438", "Balanced demonic precision."
            )
        )
    }

    private fun loadBikes(): List<BikeSpec> = try {
        val arr = JSONArray(readAsset("data/bikes.json"))
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            BikeSpec(
                id = o.getString("id"),
                name = o.getString("name"),
                cost = o.getInt("cost"),
                topSpeedMph = o.getInt("topSpeedMph"),
                accel = o.getDouble("accel").toFloat(),
                handling = o.getDouble("handling").toFloat(),
                nosPower = o.getDouble("nosPower").toFloat(),
                accentHex = o.getString("accentHex"),
                description = o.getString("description")
            )
        }
    } catch (_: Exception) {
        listOf(
            BikeSpec(
                "apex_07_bike", "APEX-07 DEMON", 0, 212,
                1.0f, 1.0f, 1.0f, "#FF2438", "Signature cyber superbike."
            )
        )
    }

    private fun loadParts(): List<PartSpec> = try {
        val arr = JSONArray(readAsset("data/parts.json"))
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            PartSpec(
                id = o.getString("id"),
                name = o.getString("name"),
                slot = o.getString("slot"),
                cost = o.getInt("cost"),
                speedBonus = o.getDouble("speedBonus").toFloat(),
                accelBonus = o.getDouble("accelBonus").toFloat(),
                gripBonus = o.getDouble("gripBonus").toFloat(),
                nosBonus = o.getDouble("nosBonus").toFloat(),
                description = o.getString("description")
            )
        }
    } catch (_: Exception) {
        emptyList()
    }

    private fun loadUpgrades(): List<UpgradeTrack> = try {
        val arr = JSONArray(readAsset("data/upgrades.json"))
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            UpgradeTrack(
                id = o.getString("id"),
                name = o.getString("name"),
                maxLevel = o.getInt("maxLevel"),
                baseCost = o.getInt("baseCost"),
                costStep = o.getInt("costStep"),
                description = o.getString("description")
            )
        }
    } catch (_: Exception) {
        emptyList()
    }

    private fun loadStages(): List<StageSpec> = try {
        val arr = JSONArray(readAsset("data/stages.json"))
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            StageSpec(
                id = o.getInt("id"),
                code = o.getString("code"),
                name = o.getString("name"),
                theme = o.getString("theme"),
                lengthSegs = o.getInt("lengthSegs"),
                checkpointEvery = o.getInt("checkpointEvery"),
                timeLimit = o.getInt("timeLimit"),
                night = o.getBoolean("night"),
                musicId = o.getString("musicId"),
                primaryHex = o.getString("primaryHex"),
                secondaryHex = o.getString("secondaryHex"),
                roadTint = o.getString("roadTint"),
                shoulderA = o.getString("shoulderA"),
                shoulderB = o.getString("shoulderB"),
                offroadA = o.getString("offroadA"),
                offroadB = o.getString("offroadB"),
                fogHex = o.getString("fogHex"),
                skyTopHex = o.getString("skyTopHex"),
                skyBottomHex = o.getString("skyBottomHex"),
                unlockCost = o.getInt("unlockCost"),
                rewardCredits = o.getInt("rewardCredits"),
                description = o.getString("description")
            )
        }
    } catch (_: Exception) {
        emptyList()
    }

    fun computeStats(garage: GarageState): BikeComputedStats {
        val bike = bikes.find { it.id == garage.equippedBikeId } ?: bikes.first()
        val rider = riders.find { it.id == garage.equippedRiderId } ?: riders.first()
        val equippedPartSpecs = parts.filter { it.id in garage.equippedParts }

        val engineLv = garage.upgradeLevels["engine"] ?: 0
        val tiresLv = garage.upgradeLevels["tires"] ?: 0
        val aeroLv = garage.upgradeLevels["aero"] ?: 0
        val nosLv = garage.upgradeLevels["nos"] ?: 0
        val lightingLv = garage.upgradeLevels["lighting"] ?: 1

        val partSpeed = equippedPartSpecs.sumOf { it.speedBonus.toDouble() }.toFloat()
        val partAccel = equippedPartSpecs.sumOf { it.accelBonus.toDouble() }.toFloat()
        val partGrip = equippedPartSpecs.sumOf { it.gripBonus.toDouble() }.toFloat()
        val partNos = equippedPartSpecs.sumOf { it.nosBonus.toDouble() }.toFloat()

        return BikeComputedStats(
            topSpeedMph = bike.topSpeedMph + engineLv * 7.5f + aeroLv * 3.2f + partSpeed,
            acceleration = bike.accel + engineLv * 0.08f + partAccel,
            grip = (bike.handling + rider.gripBonus + tiresLv * 0.09f + aeroLv * 0.04f + partGrip).coerceIn(0.8f, 2.2f),
            aeroDragFactor = (1.0f - aeroLv * 0.07f).coerceAtLeast(0.62f),
            nosPower = bike.nosPower + nosLv * 0.09f + partNos,
            nosChargeRate = 1.0f + rider.nosGainBonus + nosLv * 0.12f,
            lightingLevel = lightingLv.coerceIn(1, 5),
            underglowColorHex = garage.underglowHex
        )
    }

    fun loadGarage(): GarageState {
        if (!garageFile.exists()) return GarageState()
        return try {
            val o = JSONObject(garageFile.readText())
            val ownedRiders = o.optJSONArray("ownedRiders").toStringSet("apex_demon")
            val ownedBikes = o.optJSONArray("ownedBikes").toStringSet("apex_07_bike")
            val ownedParts = o.optJSONArray("ownedParts").toStringSet("stock_exhaust")
            val equippedParts = o.optJSONArray("equippedParts").toStringSet("stock_exhaust")
            val clearedArr = o.optJSONArray("clearedStages")
            val cleared = mutableSetOf<Int>()
            if (clearedArr != null) {
                for (i in 0 until clearedArr.length()) cleared.add(clearedArr.getInt(i))
            }

            val upObj = o.optJSONObject("upgradeLevels")
            val upgradesMap = mutableMapOf(
                "engine" to 0, "tires" to 0, "aero" to 0, "nos" to 0, "lighting" to 1
            )
            if (upObj != null) {
                upObj.keys().forEach { key -> upgradesMap[key] = upObj.optInt(key, upgradesMap[key] ?: 0) }
            }

            val bestObj = o.optJSONObject("bestTimesSec")
            val bestTimes = mutableMapOf<Int, Float>()
            if (bestObj != null) {
                bestObj.keys().forEach { key ->
                    key.toIntOrNull()?.let { id -> bestTimes[id] = bestObj.optDouble(key).toFloat() }
                }
            }

            GarageState(
                credits = o.optInt("credits", 1800),
                ownedRiders = ownedRiders,
                ownedBikes = ownedBikes,
                ownedParts = ownedParts,
                equippedRiderId = o.optString("equippedRiderId", "apex_demon"),
                equippedBikeId = o.optString("equippedBikeId", "apex_07_bike"),
                equippedParts = equippedParts,
                upgradeLevels = upgradesMap,
                underglowHex = o.optLong("underglowHex", 0xFFFF2438L),
                bestTimesSec = bestTimes,
                highScore = o.optLong("highScore", 0L),
                clearedStages = cleared
            )
        } catch (_: Exception) {
            GarageState()
        }
    }

    fun saveGarage(state: GarageState) {
        try {
            val o = JSONObject().apply {
                put("credits", state.credits)
                put("ownedRiders", JSONArray(state.ownedRiders.toList()))
                put("ownedBikes", JSONArray(state.ownedBikes.toList()))
                put("ownedParts", JSONArray(state.ownedParts.toList()))
                put("equippedRiderId", state.equippedRiderId)
                put("equippedBikeId", state.equippedBikeId)
                put("equippedParts", JSONArray(state.equippedParts.toList()))
                put("underglowHex", state.underglowHex)
                put("highScore", state.highScore)
                put("clearedStages", JSONArray(state.clearedStages.toList()))
                put("upgradeLevels", JSONObject().apply {
                    state.upgradeLevels.forEach { (k, v) -> put(k, v) }
                })
                put("bestTimesSec", JSONObject().apply {
                    state.bestTimesSec.forEach { (k, v) -> put(k.toString(), v.toDouble()) }
                })
            }
            garageFile.writeText(o.toString(2))
        } catch (_: Exception) {
        }
    }

    fun loadControlLayout(): ControlLayoutConfig {
        val defaults = ControlLayoutConfig.defaults()
        if (!layoutFile.exists()) return defaults
        return try {
            val o = JSONObject(layoutFile.readText())
            val savedVersion = o.optInt("layoutVersion", 1)
            if (savedVersion < ControlLayoutConfig.CURRENT_LAYOUT_VERSION) {
                return defaults
            }
            val globalOpacity = o.optDouble("globalOpacity", 0.88).toFloat().coerceIn(0.25f, 1.0f)
            val buttonsObj = o.optJSONObject("buttons") ?: return defaults
            val map = defaults.buttons.toMutableMap()
            ControlButtonId.entries.forEach { id ->
                val b = buttonsObj.optJSONObject(id.name)
                if (b != null) {
                    map[id] = ControlButtonConfig(
                        id = id,
                        x = b.optDouble("x", map[id]!!.x.toDouble()).toFloat().coerceIn(0.04f, 0.96f),
                        y = b.optDouble("y", map[id]!!.y.toDouble()).toFloat().coerceIn(0.18f, 0.94f),
                        w = b.optDouble("w", map[id]!!.w.toDouble()).toFloat().coerceIn(0.048f, 0.18f),
                        h = b.optDouble("h", map[id]!!.h.toDouble()).toFloat().coerceIn(0.075f, 0.24f),
                        opacity = b.optDouble("opacity", map[id]!!.opacity.toDouble()).toFloat().coerceIn(0.2f, 1.0f),
                        visible = b.optBoolean("visible", true)
                    )
                }
            }
            ControlLayoutConfig(map, globalOpacity, savedVersion)
        } catch (_: Exception) {
            defaults
        }
    }

    fun saveControlLayout(layout: ControlLayoutConfig) {
        try {
            val o = JSONObject().apply {
                put("layoutVersion", ControlLayoutConfig.CURRENT_LAYOUT_VERSION)
                put("globalOpacity", layout.globalOpacity.toDouble())
                put("buttons", JSONObject().apply {
                    layout.buttons.forEach { (id, b) ->
                        put(id.name, JSONObject().apply {
                            put("x", b.x.toDouble())
                            put("y", b.y.toDouble())
                            put("w", b.w.toDouble())
                            put("h", b.h.toDouble())
                            put("opacity", b.opacity.toDouble())
                            put("visible", b.visible)
                        })
                    }
                })
            }
            layoutFile.writeText(o.toString(2))
        } catch (_: Exception) {
        }
    }

    fun loadSettings(): GameSettings {
        if (!settingsFile.exists()) return GameSettings()
        return try {
            val o = JSONObject(settingsFile.readText())
            GameSettings(
                useKmh = o.optBoolean("useKmh", false),
                steerMode = runCatching {
                    SteerMode.valueOf(o.optString("steerMode", SteerMode.GYRO_AND_TOUCH.name))
                }.getOrDefault(SteerMode.GYRO_AND_TOUCH),
                gyroSensitivity = o.optDouble("gyroSensitivity", 1.15).toFloat().coerceIn(0.4f, 2.5f),
                quality = runCatching {
                    QualityLevel.valueOf(o.optString("quality", QualityLevel.HIGH.name))
                }.getOrDefault(QualityLevel.HIGH),
                musicVolume = o.optDouble("musicVolume", 0.6).toFloat().coerceIn(0f, 1f),
                engineVolume = o.optDouble("engineVolume", 0.75).toFloat().coerceIn(0f, 1f),
                sfxVolume = o.optDouble("sfxVolume", 0.85).toFloat().coerceIn(0f, 1f),
                showFps = o.optBoolean("showFps", true),
                hapticsEnabled = o.optBoolean("hapticsEnabled", true)
            )
        } catch (_: Exception) {
            GameSettings()
        }
    }

    fun saveSettings(settings: GameSettings) {
        try {
            val o = JSONObject().apply {
                put("useKmh", settings.useKmh)
                put("steerMode", settings.steerMode.name)
                put("gyroSensitivity", settings.gyroSensitivity.toDouble())
                put("quality", settings.quality.name)
                put("musicVolume", settings.musicVolume.toDouble())
                put("engineVolume", settings.engineVolume.toDouble())
                put("sfxVolume", settings.sfxVolume.toDouble())
                put("showFps", settings.showFps)
                put("hapticsEnabled", settings.hapticsEnabled)
            }
            settingsFile.writeText(o.toString(2))
        } catch (_: Exception) {
        }
    }

    private fun JSONArray?.toStringSet(defaultItem: String): Set<String> {
        if (this == null || length() == 0) return setOf(defaultItem)
        val set = mutableSetOf<String>()
        for (i in 0 until length()) set.add(getString(i))
        return set
    }
}
