package edu.itvo.alertavecinal.domain.repository

import edu.itvo.alertavecinal.domain.model.ResultadoDominio
import kotlinx.coroutines.flow.Flow

interface AutenticacionRepository {
    fun observarUsuarioActualId(): Flow<String?>
    suspend fun obtenerUsuarioActualId(): String?
    suspend fun obtenerCorreoActual(): String?
    suspend fun iniciarSesion(correo: String, contrasena: String): ResultadoDominio<Unit>
    suspend fun registrarse(correo: String, contrasena: String): ResultadoDominio<Unit>
    suspend fun cerrarSesion(): ResultadoDominio<Unit>
}