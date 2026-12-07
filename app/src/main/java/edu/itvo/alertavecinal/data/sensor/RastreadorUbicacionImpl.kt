package edu.itvo.alertavecinal.data.sensor

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.Looper
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import dagger.hilt.android.qualifiers.ApplicationContext
import edu.itvo.alertavecinal.domain.model.PuntoGeo
import edu.itvo.alertavecinal.domain.sensor.RastreadorUbicacion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RastreadorUbicacionImpl @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val clienteUbicacion: FusedLocationProviderClient
) : RastreadorUbicacion {

    @SuppressLint("MissingPermission")
    override fun observarUbicacion(): Flow<PuntoGeo> = callbackFlow {
        if (!tienePermisoUbicacion()) {
            close()
            return@callbackFlow
        }

        val solicitud = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY,
            INTERVALO_ACTUALIZACION_MS
        )
            .setMinUpdateIntervalMillis(INTERVALO_MINIMO_MS)
            .setMinUpdateDistanceMeters(DISTANCIA_MINIMA_METROS)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(resultado: LocationResult) {
                val ubicacion = resultado.lastLocation ?: return
                trySend(
                    PuntoGeo(
                        latitud = ubicacion.latitude,
                        longitud = ubicacion.longitude
                    )
                )
            }
        }

        try {
            clienteUbicacion.requestLocationUpdates(
                solicitud,
                callback,
                Looper.getMainLooper()
            )
        } catch (e: SecurityException) {
            close()
            return@callbackFlow
        }

        awaitClose {
            clienteUbicacion.removeLocationUpdates(callback)
        }
    }

    @SuppressLint("MissingPermission")
    override suspend fun obtenerUbicacionActual(): PuntoGeo? {
        if (!tienePermisoUbicacion()) return null

        val fuenteCancelacion = CancellationTokenSource()
        return try {
            val ultima = clienteUbicacion.lastLocation.await()
            val ubicacion = ultima ?: clienteUbicacion.getCurrentLocation(
                Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                fuenteCancelacion.token
            ).await()

            ubicacion?.let {
                PuntoGeo(
                    latitud = it.latitude,
                    longitud = it.longitude
                )
            }
        } catch (e: CancellationException) {
            fuenteCancelacion.cancel()
            throw e
        } catch (_: Exception) {
            null
        }
    }

    private fun tienePermisoUbicacion(): Boolean {
        val preciso = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val aproximado = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        return preciso || aproximado
    }

    private companion object {
        const val INTERVALO_ACTUALIZACION_MS = 10_000L
        const val INTERVALO_MINIMO_MS = 5_000L
        const val DISTANCIA_MINIMA_METROS = 25f
    }
}
