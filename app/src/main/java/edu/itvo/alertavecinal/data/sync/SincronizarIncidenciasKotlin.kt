package edu.itvo.alertavecinal.data.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import edu.itvo.alertavecinal.domain.model.ResultadoDominio
import edu.itvo.alertavecinal.domain.repository.IncidenciaRepository

@HiltWorker
class SincronizarIncidenciasWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val incidenciaRepository: IncidenciaRepository
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return when (incidenciaRepository.sincronizarPendientes()) {
            is ResultadoDominio.Exito -> Result.success()
            is ResultadoDominio.Fallo -> {
                if (runAttemptCount < 3) Result.retry() else Result.failure()
            }
        }
    }
}