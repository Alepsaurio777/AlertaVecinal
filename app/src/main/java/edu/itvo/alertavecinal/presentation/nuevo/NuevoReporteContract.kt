package edu.itvo.alertavecinal.presentation.nuevo

import edu.itvo.alertavecinal.domain.model.CategoriaIncidencia
import edu.itvo.alertavecinal.domain.model.PuntoGeo
import edu.itvo.alertavecinal.presentation.exploracion.ConfiguracionMapa

data class NuevoReporteUiState(
    val paso: Int = 1,
    val categoria: CategoriaIncidencia = CategoriaIncidencia.BACHE_VIALIDAD,
    val rutaFotoComprimida: String? = null,
    val comprimiendoFoto: Boolean = false,
    val ubicacion: PuntoGeo = PuntoGeo(
        latitud = ConfiguracionMapa.LATITUD_BASE,
        longitud = ConfiguracionMapa.LONGITUD_BASE
    ),
    val ubicacionDetectadaGps: Boolean = false,
    val buscandoUbicacion: Boolean = false,
    val titulo: String = "",
    val descripcion: String = "",
    val referenciaDireccion: String = "",
    val enviando: Boolean = false,
    val mensajeError: String? = null
)

sealed interface NuevoReporteUiEvent {
    data class SeleccionarCategoria(val categoria: CategoriaIncidencia) : NuevoReporteUiEvent
    data class ProcesarFotoUri(val uriTexto: String) : NuevoReporteUiEvent
    data object QuitarFoto : NuevoReporteUiEvent
    data object DetectarUbicacion : NuevoReporteUiEvent
    data class CambiarTitulo(val valor: String) : NuevoReporteUiEvent
    data class CambiarDescripcion(val valor: String) : NuevoReporteUiEvent
    data class CambiarReferencia(val valor: String) : NuevoReporteUiEvent
    data object SiguientePaso : NuevoReporteUiEvent
    data object PasoAnterior : NuevoReporteUiEvent
    data object Publicar : NuevoReporteUiEvent
    data object LimpiarError : NuevoReporteUiEvent
}

sealed interface NuevoReporteEfecto {
    data class ReporteCreado(val pendienteOffline: Boolean) : NuevoReporteEfecto
    data object Salir : NuevoReporteEfecto
}
