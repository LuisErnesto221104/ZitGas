package com.example.gazosmart.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.math.roundToInt

object UbicacionGpsHelper {

    fun tienePermisoUbicacion(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    suspend fun obtenerUbicacionActual(context: Context): Result<Pair<Double, Double>> {
        if (!tienePermisoUbicacion(context)) {
            return Result.failure(SecurityException("No hay permiso de ubicación concedido."))
        }

        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return Result.failure(IllegalStateException("Servicio de ubicación no disponible."))

        val gpsActivo = runCatching { lm.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false)
        val redActiva = runCatching { lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false)

        if (!gpsActivo && !redActiva) {
            return Result.failure(
                IllegalStateException("El GPS está desactivado. Activa la ubicación del dispositivo.")
            )
        }

        // 1) Intentar lectura fresca en Android 11+ (API 30+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val proveedores = buildList {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    lm.allProviders.contains(LocationManager.FUSED_PROVIDER)
                ) {
                    add(LocationManager.FUSED_PROVIDER)
                }
                if (gpsActivo) add(LocationManager.GPS_PROVIDER)
                if (redActiva) add(LocationManager.NETWORK_PROVIDER)
            }

            for (provider in proveedores) {
                val loc = withTimeoutOrNull(8_000L) {
                    solicitarUbicacionActualApi30(context, lm, provider)
                }
                if (loc != null) {
                    return Result.success(redondearCoordenadas(loc.latitude, loc.longitude))
                }
            }
        }

        // 2) Fallback: mejor última ubicación conocida
        val mejorUltima = withContext(Dispatchers.IO) {
            obtenerMejorUltimaUbicacion(lm)
        }
        if (mejorUltima != null) {
            return Result.success(redondearCoordenadas(mejorUltima.latitude, mejorUltima.longitude))
        }

        return Result.failure(
            IllegalStateException(
                "No se pudo obtener la señal GPS. Si estás en el emulador, envía una ubicación desde Extended Controls > Location."
            )
        )
    }

    @SuppressLint("MissingPermission")
    private suspend fun solicitarUbicacionActualApi30(
        context: Context,
        lm: LocationManager,
        provider: String
    ): Location? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        return suspendCancellableCoroutine { cont ->
            val signal = CancellationSignal()
            cont.invokeOnCancellation { signal.cancel() }
            try {
                lm.getCurrentLocation(
                    provider,
                    signal,
                    ContextCompat.getMainExecutor(context)
                ) { location ->
                    if (cont.isActive) {
                        cont.resume(location)
                    }
                }
            } catch (_: Exception) {
                if (cont.isActive) cont.resume(null)
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun obtenerMejorUltimaUbicacion(lm: LocationManager): Location? {
        val providers = lm.getProviders(true)
        var mejor: Location? = null
        for (provider in providers) {
            val loc = runCatching { lm.getLastKnownLocation(provider) }.getOrNull() ?: continue
            if (mejor == null || loc.accuracy < mejor.accuracy) {
                mejor = loc
            }
        }
        return mejor
    }

    private fun redondearCoordenadas(lat: Double, lon: Double): Pair<Double, Double> {
        val latR = (lat * 100_000.0).roundToInt() / 100_000.0
        val lonR = (lon * 100_000.0).roundToInt() / 100_000.0
        return latR to lonR
    }
}
