package com.example.gazosmart.data.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

object SensoresDispositivoHelper {

    /**
     * Observa el sensor de luz ambiental (TYPE_LIGHT) en lux (lx).
     * Devuelve null si el dispositivo no cuenta con sensor físico/emulado de luz.
     */
    @Composable
    fun recordarLuxAmbiental(context: Context): State<Float?> {
        val estadoLux = remember { mutableStateOf<Float?>(null) }
        DisposableEffect(context) {
            val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            val sensorLuz = sm?.getDefaultSensor(Sensor.TYPE_LIGHT)
            if (sm == null || sensorLuz == null) {
                onDispose { }
            } else {
                val listener = object : SensorEventListener {
                    override fun onSensorChanged(event: SensorEvent?) {
                        val valor = event?.values?.firstOrNull() ?: return
                        estadoLux.value = valor
                    }
                    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
                }
                sm.registerListener(listener, sensorLuz, SensorManager.SENSOR_DELAY_NORMAL)
                onDispose {
                    sm.unregisterListener(listener)
                }
            }
        }
        return estadoLux
    }

    /**
     * Observa el azimut de la brújula del dispositivo (0..359°) combinando
     * acelerómetro (TYPE_ACCELEROMETER) y magnetómetro (TYPE_MAGNETIC_FIELD).
     */
    @Composable
    fun recordarAzimutBrujula(context: Context): State<Int?> {
        val azimutEstado = remember { mutableStateOf<Int?>(null) }
        DisposableEffect(context) {
            val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            val accel = sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            val mag = sm?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
            if (sm == null || accel == null || mag == null) {
                onDispose { }
            } else {
                val gravedad = FloatArray(3)
                val geomagnetico = FloatArray(3)
                var tieneG = false
                var tieneM = false
                val rotacion = FloatArray(9)
                val orientacion = FloatArray(3)

                val listener = object : SensorEventListener {
                    override fun onSensorChanged(event: SensorEvent?) {
                        if (event == null) return
                        when (event.sensor.type) {
                            Sensor.TYPE_ACCELEROMETER -> {
                                System.arraycopy(event.values, 0, gravedad, 0, 3)
                                tieneG = true
                            }
                            Sensor.TYPE_MAGNETIC_FIELD -> {
                                System.arraycopy(event.values, 0, geomagnetico, 0, 3)
                                tieneM = true
                            }
                        }
                        if (tieneG && tieneM &&
                            SensorManager.getRotationMatrix(rotacion, null, gravedad, geomagnetico)
                        ) {
                            SensorManager.getOrientation(rotacion, orientacion)
                            val grados = ((Math.toDegrees(orientacion[0].toDouble()) + 360.0) % 360.0).roundToInt() % 360
                            azimutEstado.value = grados
                        }
                    }
                    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
                }
                sm.registerListener(listener, accel, SensorManager.SENSOR_DELAY_UI)
                sm.registerListener(listener, mag, SensorManager.SENSOR_DELAY_UI)
                onDispose {
                    sm.unregisterListener(listener)
                }
            }
        }
        return azimutEstado
    }

    /**
     * Calcula el rumbo inicial geodésico (0..359°) desde (lat1, lon1) hacia (lat2, lon2).
     */
    fun calcularRumboGrados(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Int {
        val phi1 = Math.toRadians(lat1)
        val phi2 = Math.toRadians(lat2)
        val dLambda = Math.toRadians(lon2 - lon1)
        val y = sin(dLambda) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(dLambda)
        val theta = Math.toDegrees(atan2(y, x))
        return ((theta + 360.0) % 360.0).roundToInt() % 360
    }

    fun direccionCardinal(grados: Int): String {
        val dirs = arrayOf("N", "NE", "E", "SE", "S", "SO", "O", "NO")
        val idx = ((grados + 22.5) / 45.0).toInt() % 8
        return dirs[idx]
    }
}
