package com.example.input

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.abs

/**
 * Reads device tilt in locked landscape orientation.
 * Prefers gyroscope-assisted rotation vector / gravity / accelerometer smoothly
 * so steering feels ultra-responsive on ROG Phone 5s and standard phones alike.
 */
class TiltInputController(context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val rotationSensor: Sensor? =
        sensorManager.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
            ?: sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val gravitySensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY)
    private val accelSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private var active = false
    private var hasSample = false
    private var needsAutoCalibration = true
    private var rawTilt = 0f
    private var calibrationOffset = 0f
    private var filteredTilt = 0f
    private val rotationMatrix = FloatArray(9)
    private val orientation = FloatArray(3)

    val hasHardwareSensor: Boolean
        get() = rotationSensor != null || gravitySensor != null || accelSensor != null

    fun start() {
        if (active) return
        val sensor = rotationSensor ?: gravitySensor ?: accelSensor ?: return
        hasSample = false
        needsAutoCalibration = true
        filteredTilt = 0f
        sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_GAME)
        active = true
    }

    fun stop() {
        if (!active) return
        sensorManager.unregisterListener(this)
        active = false
        hasSample = false
        needsAutoCalibration = true
        filteredTilt = 0f
    }

    fun calibrateCenter() {
        if (hasSample) {
            calibrationOffset = rawTilt
            needsAutoCalibration = false
        } else {
            needsAutoCalibration = true
        }
        filteredTilt = 0f
    }

    /**
     * Returns normalized lean steering in [-1f..1f] (negative = left, positive = right).
     * Returns 0f cleanly until the first hardware reading is captured & auto-zeroed.
     */
    fun getSteerInput(sensitivity: Float): Float {
        if (!active || !hasHardwareSensor || !hasSample || needsAutoCalibration) return 0f
        val delta = rawTilt - calibrationOffset
        val deadzone = 0.065f
        val shaped = when {
            abs(delta) < deadzone -> 0f
            delta > 0f -> (delta - deadzone)
            else -> (delta + deadzone)
        }
        val scaled = (shaped * 2.4f * sensitivity).coerceIn(-1f, 1f)
        filteredTilt += (scaled - filteredTilt) * 0.20f
        if (abs(filteredTilt) < 0.015f) filteredTilt = 0f
        return filteredTilt
    }

    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_GAME_ROTATION_VECTOR,
            Sensor.TYPE_ROTATION_VECTOR -> {
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                SensorManager.getOrientation(rotationMatrix, orientation)
                // In landscape orientation, pitch (orientation[1]) tracks steering tilt left/right
                rawTilt = -orientation[1].coerceIn(-0.85f, 0.85f)
            }

            Sensor.TYPE_GRAVITY,
            Sensor.TYPE_ACCELEROMETER -> {
                val gx = event.values[0]
                val gy = event.values[1]
                val gz = event.values[2]
                val norm = kotlin.math.sqrt((gx * gx + gy * gy + gz * gz).toDouble()).toFloat()
                    .coerceAtLeast(0.01f)
                // Landscape phone tilt left/right shifts Y component relative to gravity
                rawTilt = (gy / norm).coerceIn(-0.85f, 0.85f)
            }
        }
        hasSample = true
        if (needsAutoCalibration) {
            calibrationOffset = rawTilt
            needsAutoCalibration = false
            filteredTilt = 0f
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
