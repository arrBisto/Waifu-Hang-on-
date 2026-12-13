package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.audio.SoundEngine
import com.example.controlEditor.ControlEditorScreen
import com.example.data.ControlLayoutConfig
import com.example.data.GameRepository
import com.example.data.GameScreen
import com.example.data.GameSettings
import com.example.data.GarageState
import com.example.data.StageSpec
import com.example.input.TiltInputController
import com.example.ui.screens.GarageScreen
import com.example.ui.screens.RaceScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.StageSelectScreen
import com.example.ui.screens.TitleScreen
import com.example.ui.theme.WaifuHangOnTheme

class MainActivity : ComponentActivity() {

    private lateinit var soundEngine: SoundEngine
    private lateinit var tiltController: TiltInputController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.setDecorFitsSystemWindows(window, false)

        soundEngine = SoundEngine()
        tiltController = TiltInputController(applicationContext)
        val repository = GameRepository(applicationContext)

        setContent {
            WaifuHangOnTheme {
                WaifuHangOnApp(
                    repository = repository,
                    soundEngine = soundEngine,
                    tiltController = tiltController
                )
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            enterImmersiveLandscape()
        }
    }

    override fun onResume() {
        super.onResume()
        soundEngine.start()
    }

    override fun onPause() {
        super.onPause()
        tiltController.stop()
        soundEngine.pause()
    }

    override fun onDestroy() {
        super.onDestroy()
        tiltController.stop()
        soundEngine.release()
    }

    private fun enterImmersiveLandscape() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}

@Composable
private fun WaifuHangOnApp(
    repository: GameRepository,
    soundEngine: SoundEngine,
    tiltController: TiltInputController
) {
    var screen by remember { mutableStateOf(GameScreen.SPLASH) }
    var previousScreenBeforeEditor by remember { mutableStateOf(GameScreen.TITLE) }

    var garage by remember { mutableStateOf(GarageState()) }
    var layout by remember { mutableStateOf(ControlLayoutConfig.defaults()) }
    var settings by remember { mutableStateOf(GameSettings()) }
    var activeStage by remember { mutableStateOf<StageSpec?>(repository.stages.firstOrNull()) }
    var raceRunId by remember { mutableIntStateOf(0) }

    // Load persisted JSON files off the main thread so the first frame commits immediately
    LaunchedEffect(repository) {
        val loaded = withContext(Dispatchers.IO) {
            Triple(
                repository.loadGarage(),
                repository.loadControlLayout(),
                repository.loadSettings()
            )
        }
        garage = loaded.first
        layout = loaded.second
        settings = loaded.third
    }

    val stats = remember(garage) { repository.computeStats(garage) }
    val activeRider = remember(garage.equippedRiderId) {
        repository.riders.find { it.id == garage.equippedRiderId } ?: repository.riders.first()
    }

    LaunchedEffect(settings.musicVolume, settings.engineVolume, settings.sfxVolume) {
        soundEngine.updateVolumes(settings.musicVolume, settings.engineVolume, settings.sfxVolume)
    }

    DisposableEffect(Unit) {
        onDispose { soundEngine.pause() }
    }

    when (screen) {
        GameScreen.SPLASH -> {
            SplashScreen(
                onTapToContinue = { screen = GameScreen.TITLE }
            )
        }

        GameScreen.TITLE -> {
            TitleScreen(
                credits = garage.credits,
                highScore = garage.highScore,
                onPlayClick = { screen = GameScreen.STAGE_SELECT },
                onGarageClick = { screen = GameScreen.GARAGE },
                onControlsClick = {
                    previousScreenBeforeEditor = GameScreen.TITLE
                    screen = GameScreen.CONTROL_EDITOR
                },
                onSettingsClick = { screen = GameScreen.SETTINGS }
            )
        }

        GameScreen.STAGE_SELECT -> {
            StageSelectScreen(
                stages = repository.stages,
                garage = garage,
                onSelectStage = { stage ->
                    activeStage = stage
                    screen = GameScreen.RACE
                },
                onBack = { screen = GameScreen.TITLE }
            )
        }

        GameScreen.GARAGE -> {
            GarageScreen(
                garage = garage,
                stats = stats,
                bikes = repository.bikes,
                riders = repository.riders,
                parts = repository.parts,
                upgrades = repository.upgrades,
                useKmh = settings.useKmh,
                onUpgrade = { track ->
                    val lv = garage.upgradeLevels[track.id] ?: 0
                    val cost = track.costForNext(lv)
                    if (lv < track.maxLevel && garage.credits >= cost) {
                        val nextLevels = garage.upgradeLevels.toMutableMap().apply { put(track.id, lv + 1) }
                        garage = garage.copy(credits = garage.credits - cost, upgradeLevels = nextLevels)
                        repository.saveGarage(garage)
                    }
                },
                onSelectUnderglow = { hex ->
                    garage = garage.copy(underglowHex = hex)
                    repository.saveGarage(garage)
                },
                onBuyOrEquipBike = { bike ->
                    if (bike.id in garage.ownedBikes) {
                        garage = garage.copy(equippedBikeId = bike.id)
                    } else if (garage.credits >= bike.cost) {
                        garage = garage.copy(
                            credits = garage.credits - bike.cost,
                            ownedBikes = garage.ownedBikes + bike.id,
                            equippedBikeId = bike.id
                        )
                    }
                    repository.saveGarage(garage)
                },
                onBuyOrEquipRider = { rider ->
                    if (rider.id in garage.ownedRiders) {
                        garage = garage.copy(equippedRiderId = rider.id)
                    } else if (garage.credits >= rider.cost) {
                        garage = garage.copy(
                            credits = garage.credits - rider.cost,
                            ownedRiders = garage.ownedRiders + rider.id,
                            equippedRiderId = rider.id
                        )
                    }
                    repository.saveGarage(garage)
                },
                onBuyOrEquipPart = { part ->
                    garage = if (part.id in garage.ownedParts) {
                        val nextEquipped = if (part.id in garage.equippedParts) {
                            garage.equippedParts - part.id
                        } else {
                            // Keep only one part equipped per slot
                            val sameSlotIds = repository.parts.filter { it.slot == part.slot }.map { it.id }.toSet()
                            (garage.equippedParts - sameSlotIds) + part.id
                        }
                        garage.copy(equippedParts = nextEquipped)
                    } else if (garage.credits >= part.cost) {
                        val sameSlotIds = repository.parts.filter { it.slot == part.slot }.map { it.id }.toSet()
                        garage.copy(
                            credits = garage.credits - part.cost,
                            ownedParts = garage.ownedParts + part.id,
                            equippedParts = (garage.equippedParts - sameSlotIds) + part.id
                        )
                    } else garage
                    repository.saveGarage(garage)
                },
                onBack = { screen = GameScreen.TITLE }
            )
        }

        GameScreen.SETTINGS -> {
            SettingsScreen(
                settings = settings,
                hasGyroSensor = tiltController.hasHardwareSensor,
                onUpdateSettings = { updated ->
                    settings = updated
                    repository.saveSettings(updated)
                },
                onCalibrateGyro = {
                    tiltController.start()
                    tiltController.calibrateCenter()
                },
                onOpenControlEditor = {
                    previousScreenBeforeEditor = GameScreen.SETTINGS
                    screen = GameScreen.CONTROL_EDITOR
                },
                onBack = { screen = GameScreen.TITLE }
            )
        }

        GameScreen.CONTROL_EDITOR -> {
            ControlEditorScreen(
                initialLayout = layout,
                onSave = { updated ->
                    layout = updated
                    repository.saveControlLayout(updated)
                    screen = previousScreenBeforeEditor
                },
                onBack = { screen = previousScreenBeforeEditor }
            )
        }

        GameScreen.RACE -> {
            val stage = activeStage ?: repository.stages.first()
            val nextIdx = repository.stages.indexOfFirst { it.id == stage.id } + 1
            val nextStage = repository.stages.getOrNull(nextIdx)

            key(raceRunId, stage.id) {
                RaceScreen(
                    stage = stage,
                    riderName = activeRider.name,
                    stats = stats,
                    settings = settings,
                    layout = layout,
                    highScoreInitial = garage.highScore,
                    previousBestSec = garage.bestTimesSec[stage.id],
                    soundEngine = soundEngine,
                    tiltController = tiltController,
                    onRaceComplete = { result ->
                        val nextBestTimes = garage.bestTimesSec.toMutableMap()
                        if (result.cleared && result.isNewBest) {
                            nextBestTimes[stage.id] = result.elapsedSec
                        }
                        garage = garage.copy(
                            credits = garage.credits + result.creditsEarned,
                            highScore = maxOf(garage.highScore, result.score),
                            bestTimesSec = nextBestTimes,
                            clearedStages = if (result.cleared) garage.clearedStages + stage.id else garage.clearedStages
                        )
                        repository.saveGarage(garage)
                    },
                    onRetry = {
                        raceRunId++
                    },
                    onNextStage = nextStage?.let { ns ->
                        {
                            activeStage = ns
                            raceRunId++
                        }
                    },
                    onOpenControlEditor = {
                        previousScreenBeforeEditor = GameScreen.RACE
                        screen = GameScreen.CONTROL_EDITOR
                    },
                    onExitToMenu = { screen = GameScreen.TITLE }
                )
            }
        }
    }
}
