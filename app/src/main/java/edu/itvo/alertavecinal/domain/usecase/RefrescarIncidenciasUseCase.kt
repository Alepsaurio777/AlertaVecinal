package edu.itvo.alertavecinal.domain.usecase

import edu.itvo.alertavecinal.domain.model.PuntoGeo
import edu.itvo.alertavecinal.domain.model.ResultadoDominio
import edu.itvo.alertavecinal.domain.reglas.ReglasDominio
import edu.itvo.alertavecinal.domain.repository.IncidenciaRepository

class RefrescarIncidenciasUseCase(
    private val incidenciaRepository: IncidenciaRepository
) {
    suspend operator fun invoke(
        centro: PuntoGeo,
        radioKm: Int
    ): ResultadoDominio<Unit> {
        ReglasDominio.validarCoordenadas(centro)?.let { error ->
            return ResultadoDominio.Fallo(error)
        }
        ReglasDominio.validarRadio(radioKm)?.let { error ->
            return ResultadoDominio.Fallo(error)
        }

        return incidenciaRepository.refrescarIncidenciasCercanas(
            centro = centro,
            radioKm = radioKm
        )
    }
}