package edu.itvo.alertavecinal.data.repository

import edu.itvo.alertavecinal.data.local.dao.IncidenciaDao
import edu.itvo.alertavecinal.data.remote.esErrorDeRed
import edu.itvo.alertavecinal.domain.model.ErrorDominio
import edu.itvo.alertavecinal.domain.model.ResultadoDominio
import edu.itvo.alertavecinal.domain.repository.AutenticacionRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class AutenticacionRepositoryImpl @Inject constructor(
    private val supabase: SupabaseClient,
    private val incidenciaDao: IncidenciaDao
) : AutenticacionRepository {

    override fun observarUsuarioActualId(): Flow<String?> {
        return supabase.auth.sessionStatus.map { estado ->
            when (estado) {
                is SessionStatus.Authenticated -> estado.session.user?.id
                else -> null
            }
        }
    }

    override suspend fun obtenerUsuarioActualId(): String? {
        return supabase.auth.currentUserOrNull()?.id
    }

    override suspend fun obtenerCorreoActual(): String? {
        return supabase.auth.currentUserOrNull()?.email
    }

    override suspend fun iniciarSesion(
        correo: String,
        contrasena: String
    ): ResultadoDominio<Unit> {
        return try {
            supabase.auth.signInWith(Email) {
                email = correo.trim()
                password = contrasena
            }
            ResultadoDominio.Exito(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (e.esErrorDeRed()) {
                return ResultadoDominio.Fallo(ErrorDominio.SinConexion)
            }
            val mensaje = e.message.orEmpty().lowercase()
            val error = when {
                "invalid login" in mensaje || "invalid credentials" in mensaje ->
                    ErrorDominio.CredencialesInvalidas
                else -> ErrorDominio.ErrorDesconocido
            }
            ResultadoDominio.Fallo(error)
        }
    }

    override suspend fun registrarse(
        correo: String,
        contrasena: String
    ): ResultadoDominio<Unit> {
        return try {
            supabase.auth.signUpWith(Email) {
                email = correo.trim()
                password = contrasena
            }
            ResultadoDominio.Exito(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (e.esErrorDeRed()) {
                return ResultadoDominio.Fallo(ErrorDominio.SinConexion)
            }
            val mensaje = e.message.orEmpty().lowercase()
            val error = when {
                "already registered" in mensaje || "already exists" in mensaje ->
                    ErrorDominio.CorreoYaRegistrado
                else -> ErrorDominio.ErrorDesconocido
            }
            ResultadoDominio.Fallo(error)
        }
    }

    override suspend fun cerrarSesion(): ResultadoDominio<Unit> {
        return try {
            supabase.auth.signOut()
            incidenciaDao.limpiarVotosUsuario()
            ResultadoDominio.Exito(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val error = if (e.esErrorDeRed()) ErrorDominio.SinConexion else ErrorDominio.ErrorDesconocido
            ResultadoDominio.Fallo(error)
        }
    }
}