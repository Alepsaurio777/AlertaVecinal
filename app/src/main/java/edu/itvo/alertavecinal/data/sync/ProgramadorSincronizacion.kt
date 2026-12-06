package edu.itvo.alertavecinal.data.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProgramadorSincronizacion @Inject constructor(
    @ApplicationContext private val context: Context
) {

    fun programarSincronizacionPendientes() {
        val restricciones = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val solicitud = OneTimeWorkRequestBuilder<SincronizarIncidenciasWorker>()
            .setConstraints(restricciones)
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                30,
                TimeUnit.SECONDS
            )
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            NOMBRE_TRABAJO_UNICO,
            ExistingWorkPolicy.KEEP,
            solicitud
        )
    }

    companion object {
        private const val NOMBRE_TRABAJO_UNICO = "sincronizar_incidencias_pendientes"
    }
}