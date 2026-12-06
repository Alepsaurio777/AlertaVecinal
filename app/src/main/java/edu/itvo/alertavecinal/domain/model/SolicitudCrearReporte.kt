package edu.itvo.alertavecinal.domain.model
// Lo que rellena el usuario
data class SolicitudCrearReporte (
    val titulo: String,
    val descripcion: String,
    val categoria: CategoriaIncidencia,
    val ubicacion: PuntoGeo,
    val referenciaDireccion: String? = null,
    val rutaFotoLocal: String? = null
)