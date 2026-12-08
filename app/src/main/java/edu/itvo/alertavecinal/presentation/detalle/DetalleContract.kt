package edu.itvo.alertavecinal.presentation.detalle

import edu.itvo.alertavecinal.domain.model.EstadoIncidencia
import edu.itvo.alertavecinal.domain.model.ReporteIncidencia
import edu.itvo.alertavecinal.domain.reglas.ReglasDominio

data class DetalleUiState(
    val reporte: ReporteIncidencia? = null,
    val cargando: Boolean = true,
    val usuarioActualId: String? = null,
    val procesandoVoto: Boolean = false,
    val procesandoEstado: Boolean = false,
    val mensajeError: String? = null,
    val mensajeInfo: String? = null
) {
    val esAutor: Boolean
        get() = reporte != null && usuarioActualId != null && reporte.autorId == usuarioActualId

    val puedeMarcarResuelto: Boolean
        get() = esAutor && reporte != null &&
            ReglasDominio.esTransicionValida(reporte.estado, EstadoIncidencia.RESUELTO)

    val puedeMarcarEnRevision: Boolean
        get() = esAutor && reporte != null &&
            ReglasDominio.esTransicionValida(reporte.estado, EstadoIncidencia.EN_REVISION)
}

sealed interface DetalleUiEvent {
    data object AlternarVoto : DetalleUiEvent
    data class CambiarEstado(val nuevoEstado: EstadoIncidencia) : DetalleUiEvent
    data object LimpiarMensajes : DetalleUiEvent
}

sealed interface DetalleEfecto {
    data object RequiereLogin : DetalleEfecto
}
