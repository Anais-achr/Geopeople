package com.example.avelune.game.assets

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext

object PhysicEngine {
    enum class Normale {
        UP, DOWN, LEFT, RIGHT, NONE
    }

    val GRAVITY = Offset(0f, 600f)
    const val JUMP_FORCE = 200f
    const val WORLD_SPEED = 1.5f
    const val DEFAULT_LIGHT_DARK_LIMIT = -1f // Sentinelle pour la calibration auto

    data class SATResult(
        val colliding: Boolean,
        val normale: Normale,
        val depth: Float,
        val mtv: Offset
    ) {
        companion object {
            val NONE = SATResult(false, Normale.NONE, 0f, Offset.Zero)
        }
    }

    fun sat(pos1: Offset, size1: Size, pos2: Offset, size2: Size): SATResult {
        if (pos1.x + size1.width < pos2.x || pos1.x > pos2.x + size2.width ||
            pos1.y + size1.height < pos2.y || pos1.y > pos2.y + size2.height) {
            return SATResult.NONE
        }

        val overlapX = minOf(pos1.x + size1.width, pos2.x + size2.width) - maxOf(pos1.x, pos2.x)
        val overlapY = minOf(pos1.y + size1.height, pos2.y + size2.height) - maxOf(pos1.y, pos2.y)

        val center1X = pos1.x + size1.width / 2f
        val center1Y = pos1.y + size1.height / 2f
        val center2X = pos2.x + size2.width / 2f
        val center2Y = pos2.y + size2.height / 2f

        return if (overlapX < overlapY) {
            if (center1X < center2X) SATResult(true, Normale.LEFT, overlapX, Offset(-overlapX, 0f))
            else SATResult(true, Normale.RIGHT, overlapX, Offset(overlapX, 0f))
        } else {
            if (center1Y < center2Y) SATResult(true, Normale.UP, overlapY, Offset(0f, -overlapY))
            else SATResult(true, Normale.DOWN, overlapY, Offset(0f, overlapY))
        }
    }

    @Composable
    fun tiltState(): State<Float> {
        val tilt = remember { mutableFloatStateOf(0f) }
        val context = LocalContext.current
        DisposableEffect(context) {
            val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
            val sensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) { tilt.floatValue = event.values[1] }
                override fun onAccuracyChanged(s: Sensor?, a: Int) {}
            }
            sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
            onDispose { sensorManager.unregisterListener(listener) }
        }
        return tilt
    }

    @Composable
    fun luminosityState(): State<Float> {
        // Initialisé très haut pour garantir le mode LIGHT au tout début
        val luminosity = remember { mutableFloatStateOf(1000000f) }
        val context = LocalContext.current
        DisposableEffect(context) {
            val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
            val lightSensor = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT)
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val v = event.values[0]
                    if (v > 0 || luminosity.floatValue == 1000000f) {
                        luminosity.floatValue = v
                    }
                }
                override fun onAccuracyChanged(s: Sensor?, a: Int) {}
            }
            sensorManager.registerListener(listener, lightSensor, SensorManager.SENSOR_DELAY_FASTEST)
            onDispose { sensorManager.unregisterListener(listener) }
        }
        return luminosity
    }

    @Composable
    fun averageLuminosityState(sampleCount: Int = 10): State<Float> {
        val average = remember { mutableFloatStateOf(-1f) }
        val context = LocalContext.current

        DisposableEffect(context) {
            val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
            val lightSensor = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT)

            if (lightSensor == null) {
                average.floatValue = -1f
                return@DisposableEffect onDispose {}
            }

            val samples = ArrayDeque<Float>(sampleCount)
            var isWarmedUp = false

            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    // Ignore la première valeur (souvent une valeur cache du capteur)
                    if (!isWarmedUp) { isWarmedUp = true; return }

                    if (samples.size < sampleCount) {
                        samples.addLast(event.values[0])

                        if (samples.size == sampleCount) {
                            average.floatValue = samples.sum() / samples.size
                        }
                    }
                }

                override fun onAccuracyChanged(s: Sensor?, a: Int) {}
            }

            sensorManager.registerListener(
                listener,
                lightSensor,
                SensorManager.SENSOR_DELAY_FASTEST
            )

            onDispose { sensorManager.unregisterListener(listener) }
        }

        return average
    }
}
