package edu.itvo.alertavecinal.domain.usecase

import edu.itvo.alertavecinal.domain.model.CategoriaIncidencia
import edu.itvo.alertavecinal.domain.model.PuntoGeo
import edu.itvo.alertavecinal.domain.model.ReporteIncidencia
import edu.itvo.alertavecinal.domain.repository.IncidenciaRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
// Clase con variable IncidenciaRepository

class ObservarIncidenciasCercanasUseCase(
    //constructor
    private val incidenciaRepository: IncidenciaRepository
) {
    operator fun invoke(
        centro: PuntoGeo,
        radioKm: Int,
        categorias: Set<CategoriaIncidencia>
    ): Flow<List<ReporteIncidencia>> {

        if (categorias.isEmpty()) return flowOf(emptyList())

        return incidenciaRepository.observarIncidenciasCercanas(
            centro = centro,
            radioKm = radioKm,
            categorias = categorias
        )
    }
}
