package edu.itvo.alertavecinal.data.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import edu.itvo.alertavecinal.data.contrato.ConstantesLocales
import edu.itvo.alertavecinal.domain.model.ErrorDominio
import edu.itvo.alertavecinal.domain.model.ResultadoDominio
import edu.itvo.alertavecinal.domain.usecase.SincronizarPendientesUseCase
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

@HiltWorker
class SincronizarIncidenciasWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val sincronizarPendientesUseCase: SincronizarPendientesUseCase,
    private val supabase: SupabaseClient
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        // Espera a que Supabase termine de restaurar el token local si el proceso arranco en frio
        withTimeoutOrNull(ESPERA_SESION_MS) {
            supabase.auth.sessionStatus.first { it !is SessionStatus.Initializing }
        }

        return when (val resultado = sincronizarPendientesUseCase()) {
            is ResultadoDominio.Exito -> Result.success()
            is ResultadoDominio.Fallo -> when (resultado.error) {
                ErrorDominio.SinSesion -> Result.success()
                else -> if (runAttemptCount < ConstantesLocales.Sincronizacion.MAX_REINTENTOS) {
                    Result.retry()
                } else {
                    Result.failure()
                }
            }
        }
    }

    private companion object {
        const val ESPERA_SESION_MS = 10_000L
    }
}