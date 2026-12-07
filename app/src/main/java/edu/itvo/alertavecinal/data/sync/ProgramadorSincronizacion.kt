package edu.itvo.alertavecinal.data.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import edu.itvo.alertavecinal.data.contrato.ConstantesLocales
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProgramadorSincronizacion @Inject constructor(
    @param:ApplicationContext private val context: Context
) {

    fun programarSincronizacionPendientes() {
        val restricciones = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val solicitud = OneTimeWorkRequestBuilder<SincronizarIncidenciasWorker>()
            .setConstraints(restricciones)
            .addTag(ConstantesLocales.Sincronizacion.ETIQUETA_TRABAJO)
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                ConstantesLocales.Sincronizacion.ESPERA_INICIAL_SEGUNDOS,
                TimeUnit.SECONDS
            )
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            ConstantesLocales.Sincronizacion.TRABAJO_UNICO,
            ExistingWorkPolicy.KEEP,
            solicitud
        )
    }
}