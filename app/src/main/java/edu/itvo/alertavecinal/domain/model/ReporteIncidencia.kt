package edu.itvo.alertavecinal.domain.model


// Asi se veran los reportes completos, una vez que ya los rellenaron todos.
data class ReporteIncidencia(
    val id: String,
    val autorId: String,
    val titulo: String,
    val descripcion: String,
    val categoria: CategoriaIncidencia,
    val estado: EstadoIncidencia,
    val ubicacion: PuntoGeo,
    val referenciaDireccion: String? = null,
    val rutaFoto: String? = null,
    val totalVotos: Int = 0,
    val usuarioVoto: Boolean = false,
    val estadoSincronizacion: EstadoSincronizacion = EstadoSincronizacion.SINCRONIZADO,
    val creadoEnMs: Long,
    val actualizadoEnMs: Long
)