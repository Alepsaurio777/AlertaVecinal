package edu.itvo.alertavecinal.domain.usecase

import edu.itvo.alertavecinal.domain.model.ErrorDominio
import edu.itvo.alertavecinal.domain.model.EstadoIncidencia
import edu.itvo.alertavecinal.domain.model.ResultadoDominio
import edu.itvo.alertavecinal.domain.reglas.ReglasDominio
import edu.itvo.alertavecinal.domain.repository.AutenticacionRepository
import edu.itvo.alertavecinal.domain.repository.IncidenciaRepository

class CambiarEstadoIncidenciaUseCase(
    private val incidenciaRepository: IncidenciaRepository,
    private val autenticacionRepository: AutenticacionRepository
) {
    suspend operator fun invoke(
        incidenciaId: String,
        nuevoEstado: EstadoIncidencia
    ): ResultadoDominio<Unit> {
        val usuarioActualId = autenticacionRepository.obtenerUsuarioActualId()
            ?: return ResultadoDominio.Fallo(ErrorDominio.SinSesion)

        val reporte = incidenciaRepository.obtenerIncidenciaPorId(incidenciaId)
            ?: return ResultadoDominio.Fallo(ErrorDominio.IncidenciaNoEncontrada)

        ReglasDominio.validarCambioEstado(
            reporte = reporte,
            usuarioActualId = usuarioActualId,
            nuevoEstado = nuevoEstado
        )?.let { error ->
            return ResultadoDominio.Fallo(error)
        }

        return incidenciaRepository.cambiarEstado(
            incidenciaId = incidenciaId,
            nuevoEstado = nuevoEstado
        )
    }
}