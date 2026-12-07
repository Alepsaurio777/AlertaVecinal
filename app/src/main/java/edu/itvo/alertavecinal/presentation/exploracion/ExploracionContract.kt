package edu.itvo.alertavecinal.presentation.exploracion

import edu.itvo.alertavecinal.data.contrato.ConstantesLocales
import edu.itvo.alertavecinal.domain.model.CategoriaIncidencia
import edu.itvo.alertavecinal.domain.model.PuntoGeo
import edu.itvo.alertavecinal.domain.model.ReporteIncidencia
import edu.itvo.alertavecinal.domain.reglas.ReglasDominio

enum class PestanaExploracion {
    MAPA,
    LISTA
}

data class ExploracionUiState(
    val pestana: PestanaExploracion = PestanaExploracion.MAPA,
    val centro: PuntoGeo = PuntoGeo(
        latitud = ConstantesLocales.MapaOaxaca.LATITUD_BASE,
        longitud = ConstantesLocales.MapaOaxaca.LONGITUD_BASE
    ),
    val ubicacionUsuarioDetectada: Boolean = false,
    val radioKm: Int = ReglasDominio.RADIO_POR_DEFECTO_KM,
    val categoriasVisibles: Set<CategoriaIncidencia> = CategoriaIncidencia.entries.toSet(),
    val reportes: List<ReporteIncidencia> = emptyList(),
    val reporteSeleccionado: ReporteIncidencia? = null,
    val mostrarFiltros: Boolean = false,
    val cargando: Boolean = false,
    val sinConexion: Boolean = false,
    val mensajeError: String? = null,
    val permisoUbicacionConcedido: Boolean = false,
    val triggerCentrarMapa: Int = 0
)

sealed interface ExploracionUiEvent {
    data class CambiarPestana(val pestana: PestanaExploracion) : ExploracionUiEvent
    data class SeleccionarReporte(val reporte: ReporteIncidencia?) : ExploracionUiEvent
    data object AbrirFiltros : ExploracionUiEvent
    data object CerrarFiltros : ExploracionUiEvent
    data class AplicarFiltros(
        val radioKm: Int,
        val categorias: Set<CategoriaIncidencia>
    ) : ExploracionUiEvent
    data object RestablecerFiltros : ExploracionUiEvent
    data object Refrescar : ExploracionUiEvent
    data object CentrarEnMiUbicacion : ExploracionUiEvent
    data class PermisoUbicacionResultado(val concedido: Boolean) : ExploracionUiEvent
    data object LimpiarError : ExploracionUiEvent
}
