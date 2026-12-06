package edu.itvo.alertavecinal.domain.usecase

import edu.itvo.alertavecinal.domain.model.ErrorDominio
import edu.itvo.alertavecinal.domain.model.ResultadoDominio
import edu.itvo.alertavecinal.domain.repository.AutenticacionRepository
import edu.itvo.alertavecinal.domain.repository.IncidenciaRepository

class AlternarVotoUseCase(
    private val incidenciaRepository: IncidenciaRepository,
    private val autenticacionRepository: AutenticacionRepository
) {
    suspend operator fun invoke(incidenciaId: String): ResultadoDominio<Unit> {
        autenticacionRepository.obtenerUsuarioActualId()
            ?: return ResultadoDominio.Fallo(ErrorDominio.SinSesion)

        return incidenciaRepository.alternarVoto(incidenciaId)
    }
}