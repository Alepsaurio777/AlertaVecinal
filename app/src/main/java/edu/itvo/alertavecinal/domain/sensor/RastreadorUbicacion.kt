package edu.itvo.alertavecinal.domain.sensor

import edu.itvo.alertavecinal.domain.model.PuntoGeo
import kotlinx.coroutines.flow.Flow

interface RastreadorUbicacion {
    fun observarUbicacion(): Flow<PuntoGeo>
    suspend fun obtenerUbicacionActual(): PuntoGeo?
}