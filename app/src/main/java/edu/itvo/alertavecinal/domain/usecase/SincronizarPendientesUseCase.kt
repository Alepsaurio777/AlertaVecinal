package edu.itvo.alertavecinal.domain.usecase

import edu.itvo.alertavecinal.domain.model.ErrorDominio
import edu.itvo.alertavecinal.domain.model.ResultadoDominio
import edu.itvo.alertavecinal.domain.repository.AutenticacionRepository
import edu.itvo.alertavecinal.domain.repository.IncidenciaRepository

class SincronizarPendientesUseCase(
    private val incidenciaRepository: IncidenciaRepository,
    private val autenticacionRepository: AutenticacionRepository
) {
    suspend operator fun invoke(): ResultadoDominio<Int> {
        autenticacionRepository.obtenerUsuarioActualId()
            ?: return ResultadoDominio.Fallo(ErrorDominio.SinSesion)

        return incidenciaRepository.sincronizarPendientes()
    }
}