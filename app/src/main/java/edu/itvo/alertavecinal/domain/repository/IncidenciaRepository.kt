package edu.itvo.alertavecinal.domain.repository

import edu.itvo.alertavecinal.domain.model.CategoriaIncidencia
import edu.itvo.alertavecinal.domain.model.EstadoIncidencia
import edu.itvo.alertavecinal.domain.model.PuntoGeo
import edu.itvo.alertavecinal.domain.model.ReporteIncidencia
import edu.itvo.alertavecinal.domain.model.ResultadoDominio
import edu.itvo.alertavecinal.domain.model.SolicitudCrearReporte
import kotlinx.coroutines.flow.Flow

// Crea una interfaz con funciones suspendidas




interface IncidenciaRepository {
    fun observarIncidenciasCercanas(
        centro: PuntoGeo,
        radioKm: Int,
        categorias: Set<CategoriaIncidencia>
        // Aca devuelve una lista con observer.
    ): Flow<List<ReporteIncidencia>>

    suspend fun refrescarIncidenciasCercanas(
        centro: PuntoGeo,
        radioKm: Int
    ): ResultadoDominio<Unit>

    suspend fun obtenerIncidenciaPorId(id: String): ReporteIncidencia?

    suspend fun crearReporte(
        solicitud: SolicitudCrearReporte
    ): ResultadoDominio<ReporteIncidencia>

    suspend fun alternarVoto(incidenciaId: String): ResultadoDominio<Unit>

    suspend fun cambiarEstado(
        incidenciaId: String,
        nuevoEstado: EstadoIncidencia
    ): ResultadoDominio<Unit>

    suspend fun sincronizarPendientes(): ResultadoDominio<Int>

    fun observarIncidenciaPorId(id: String): Flow<ReporteIncidencia?>

    fun observarCambiosRemotos(): Flow<Unit>
}