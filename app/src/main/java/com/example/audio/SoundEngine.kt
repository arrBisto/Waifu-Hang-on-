package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Zero-dependency real-time Kotlin audio synthesizer using AudioTrack.
 * Generates:
 *  - Continuous RPM-pitched superbike engine loop (+ NOS turbine whine)
 *  - Per-stage synthwave / J-rock bassline pulse BGM
 *  - Tire drift screech, crash boom, checkpoint chime, NOS whoosh, stage clear fanfare
 */
class SoundEngine {

    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var audioJob: Job? = null
    private var track: AudioTrack? = null

    @Volatile private var rpmRatio: Float = 0.08f
    @Volatile private var speedRatio: Float = 0f
    @Volatile private var nosActive: Boolean = false
    @Volatile private var drifting: Boolean = false
    @Volatile private var racingActive: Boolean = false
    @Volatile private var stageTheme: String = "CYBER"

    @Volatile private var engineVol: Float = 0.75f
    @Volatile private var musicVol: Float = 0.6f
    @Volatile private var sfxVol: Float = 0.85f

    @Volatile private var crashTrigger = 0f
    @Volatile private var chimeTrigger = 0f
    @Volatile private var nosBurstTrigger = 0f
    @Volatile private var fanfareTrigger = 0f

    private var enginePhase = 0.0
    private var subPhase = 0.0
    private var nosPhase = 0.0
    private var musicTime = 0.0
    private var noiseLp = 0f

    fun updateVolumes(music: Float, engine: Float, sfx: Float) {
        musicVol = music.coerceIn(0f, 1f)
        engineVol = engine.coerceIn(0f, 1f)
        sfxVol = sfx.coerceIn(0f, 1f)
    }

    fun updateRaceState(
        active: Boolean,
        rpm: Float,
        speed: Float,
        isNos: Boolean,
        isDrift: Boolean,
        theme: String
    ) {
        racingActive = active
        rpmRatio = rpm.coerceIn(0f, 1.15f)
        speedRatio = speed.coerceIn(0f, 1.3f)
        nosActive = isNos
        drifting = isDrift
        stageTheme = theme
    }

    fun playCrash() { crashTrigger = 1f }
    fun playCheckpoint() { chimeTrigger = 1f }
    fun playNosIgnition() { nosBurstTrigger = 1f }
    fun playStageClear() { fanfareTrigger = 1f }

    fun start() {
        if (audioJob?.isActive == true) return
        audioJob = scope.launch {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(2048)

            val audioTrack = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Exception) {
                return@launch
            }

            if (!isActive) {
                runCatching { audioTrack.release() }
                return@launch
            }

            track = audioTrack
            runCatching { audioTrack.play() }

            val chunk = ShortArray(512)
            val dt = 1.0 / sampleRate
            while (isActive) {
                var i = 0
                while (i < chunk.size) {
                    var mix = 0f

                    // 1. Pitched superbike engine (layered saw + sub harmonic + NOS whine)
                    if (racingActive && engineVol > 0.01f) {
                        val baseFreq = 68.0 + rpmRatio * 235.0 + (if (nosActive) 75.0 else 0.0)
                        enginePhase = (enginePhase + baseFreq * dt) % 1.0
                        subPhase = (subPhase + (baseFreq * 0.5) * dt) % 1.0
                        val saw = (enginePhase * 2.0 - 1.0).toFloat()
                        val pulse = if (enginePhase < 0.35) 0.6f else -0.4f
                        val sub = sin(subPhase * 2.0 * PI).toFloat()
                        var engineSample = (saw * 0.42f + pulse * 0.25f + sub * 0.33f) * (0.28f + speedRatio * 0.38f)

                        if (nosActive) {
                            nosPhase = (nosPhase + (920.0 + speedRatio * 480.0) * dt) % 1.0
                            engineSample += sin(nosPhase * 2.0 * PI).toFloat() * 0.14f
                        }
                        mix += engineSample * engineVol * 0.42f
                    }

                    // 2. Per-stage synthwave / J-rock bassline pulse
                    if (musicVol > 0.01f) {
                        musicTime += dt
                        val bpm = when (stageTheme) {
                            "CYBER" -> 136.0
                            "CHERRY" -> 144.0
                            "FOREST" -> 128.0
                            else -> 156.0
                        }
                        val beatPos = musicTime * bpm / 60.0
                        val step = (beatPos * 2.0).toInt() % 16
                        val stepFrac = (beatPos * 2.0) % 1.0
                        val notes = when (stageTheme) {
                            "CYBER" -> doubleArrayOf(55.0, 55.0, 65.4, 55.0, 73.4, 55.0, 65.4, 82.4)
                            "CHERRY" -> doubleArrayOf(73.4, 73.4, 87.3, 98.0, 82.4, 82.4, 98.0, 110.0)
                            "FOREST" -> doubleArrayOf(61.7, 61.7, 73.4, 82.4, 65.4, 65.4, 82.4, 92.5)
                            else -> doubleArrayOf(55.0, 55.0, 55.0, 69.3, 61.7, 61.7, 82.4, 73.4)
                        }
                        val freq = notes[step % notes.size]
                        val env = (1.0 - stepFrac).coerceIn(0.0, 1.0).toFloat()
                        val bass = sin(musicTime * freq * 2.0 * PI).toFloat() * env * env * 0.55f
                        val arpFreq = freq * when (step % 4) { 0 -> 4.0; 1 -> 5.0; 2 -> 6.0; else -> 8.0 }
                        val arp = sin(musicTime * arpFreq * 2.0 * PI).toFloat() * (env * 0.14f)
                        val kickEnv = if (step % 2 == 0) (1.0 - stepFrac * 2.2).coerceIn(0.0, 1.0).toFloat() else 0f
                        val kick = sin(musicTime * (45.0 + kickEnv * 110.0) * 2.0 * PI).toFloat() * kickEnv * 0.45f

                        val musicGain = if (racingActive) 0.22f else 0.14f
                        mix += (bass + arp + kick) * musicVol * musicGain
                    }

                    // 3. SFX: Tire drift screech (filtered white noise)
                    if (racingActive && drifting && sfxVol > 0.01f) {
                        val n = Random.nextFloat() * 2f - 1f
                        noiseLp += (n - noiseLp) * 0.22f
                        val screech = (n - noiseLp) * (0.12f + speedRatio * 0.1f)
                        mix += screech * sfxVol * 0.48f
                    }

                    // 4. SFX: Crash impact boom
                    if (crashTrigger > 0.01f) {
                        val n = Random.nextFloat() * 2f - 1f
                        mix += n * crashTrigger * sfxVol * 0.55f
                        crashTrigger = (crashTrigger - dt.toFloat() * 2.4f).coerceAtLeast(0f)
                    }

                    // 5. SFX: Checkpoint chime arpeggio
                    if (chimeTrigger > 0.01f) {
                        val progress = 1f - chimeTrigger
                        val freq = when {
                            progress < 0.28f -> 587.33
                            progress < 0.56f -> 880.0
                            else -> 1174.66
                        }
                        mix += sin(progress * 2.0 * PI * freq * 0.35).toFloat() * chimeTrigger * sfxVol * 0.36f
                        chimeTrigger = (chimeTrigger - dt.toFloat() * 1.9f).coerceAtLeast(0f)
                    }

                    // 6. SFX: NOS ignition whoosh
                    if (nosBurstTrigger > 0.01f) {
                        val n = Random.nextFloat() * 2f - 1f
                        mix += (n * 0.3f + sin((1f - nosBurstTrigger) * 600.0 * 2.0 * PI).toFloat() * 0.2f) *
                            nosBurstTrigger * sfxVol * 0.42f
                        nosBurstTrigger = (nosBurstTrigger - dt.toFloat() * 2.2f).coerceAtLeast(0f)
                    }

                    // 7. SFX: Stage Clear fanfare
                    if (fanfareTrigger > 0.01f) {
                        val p = 1f - fanfareTrigger
                        val f = when {
                            p < 0.25f -> 523.25
                            p < 0.50f -> 659.25
                            p < 0.75f -> 783.99
                            else -> 1046.50
                        }
                        mix += sin(musicTime * f * 2.0 * PI).toFloat() * fanfareTrigger * sfxVol * 0.38f
                        fanfareTrigger = (fanfareTrigger - dt.toFloat() * 0.9f).coerceAtLeast(0f)
                    }

                    val clamped = (mix.coerceIn(-0.98f, 0.98f) * Short.MAX_VALUE).toInt().toShort()
                    chunk[i] = clamped
                    i++
                }
                runCatching { audioTrack.write(chunk, 0, chunk.size) }
            }
        }
    }

    fun pause() {
        audioJob?.cancel()
        audioJob = null
        runCatching { track?.pause(); track?.flush(); track?.release() }
        track = null
    }

    fun release() {
        pause()
        scope.cancel()
    }
}
