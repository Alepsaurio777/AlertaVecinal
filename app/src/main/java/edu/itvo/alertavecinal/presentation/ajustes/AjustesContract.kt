package edu.itvo.alertavecinal.presentation.ajustes

import edu.itvo.alertavecinal.domain.model.ModoTema
import edu.itvo.alertavecinal.domain.reglas.ReglasDominio

data class AjustesUiState(
    val correoUsuario: String? = null,
    val sesionActiva: Boolean = false,
    val radioBusquedaKm: Int = ReglasDominio.RADIO_POR_DEFECTO_KM,
    val modoTema: ModoTema = ModoTema.SISTEMA,
    val mostrarDialogoRadio: Boolean = false,
    val cerrandoSesion: Boolean = false,
    val mensajeError: String? = null
)

sealed interface AjustesUiEvent {
    data object AbrirDialogoRadio : AjustesUiEvent
    data object CerrarDialogoRadio : AjustesUiEvent
    data class GuardarRadio(val radioKm: Int) : AjustesUiEvent
    data class CambiarModoTema(val modoTema: ModoTema) : AjustesUiEvent
    data object CerrarSesion : AjustesUiEvent
    data object LimpiarError : AjustesUiEvent
}

sealed interface AjustesEfecto {
    data object SesionCerrada : AjustesEfecto
}
