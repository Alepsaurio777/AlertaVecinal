package edu.itvo.alertavecinal.domain.usecase

import edu.itvo.alertavecinal.domain.model.ErrorDominio
import edu.itvo.alertavecinal.domain.model.ReporteIncidencia
import edu.itvo.alertavecinal.domain.model.ResultadoDominio
import edu.itvo.alertavecinal.domain.model.SolicitudCrearReporte
import edu.itvo.alertavecinal.domain.reglas.ReglasDominio
import edu.itvo.alertavecinal.domain.repository.AutenticacionRepository
import edu.itvo.alertavecinal.domain.repository.IncidenciaRepository



class CrearReporteUseCase(
    private val incidenciaRepository: IncidenciaRepository,
    private val autenticacionRepository: AutenticacionRepository
) {
    suspend operator fun invoke(
        solicitud: SolicitudCrearReporte
    ): ResultadoDominio<ReporteIncidencia> {
        autenticacionRepository.obtenerUsuarioActualId()
            ?: return ResultadoDominio.Fallo(ErrorDominio.SinSesion)

        ReglasDominio.validarSolicitud(solicitud)?.let { error ->
            return ResultadoDominio.Fallo(error)
        }

        return incidenciaRepository.crearReporte(solicitud)
    }
}