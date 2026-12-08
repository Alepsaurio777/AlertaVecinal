package edu.itvo.alertavecinal.presentation.ajustes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import edu.itvo.alertavecinal.domain.model.ModoTema
import edu.itvo.alertavecinal.domain.model.ResultadoDominio
import edu.itvo.alertavecinal.domain.reglas.ReglasDominio
import edu.itvo.alertavecinal.domain.repository.AutenticacionRepository
import edu.itvo.alertavecinal.domain.repository.PreferenciasRepository
import edu.itvo.alertavecinal.presentation.mapper.aMensajeUsuario
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AjustesViewModel @Inject constructor(
    private val preferenciasRepository: PreferenciasRepository,
    private val autenticacionRepository: AutenticacionRepository
) : ViewModel() {

    private val _estado = MutableStateFlow(AjustesUiState())
    val estado: StateFlow<AjustesUiState> = _estado.asStateFlow()

    private val _efectos = MutableSharedFlow<AjustesEfecto>()
    val efectos: SharedFlow<AjustesEfecto> = _efectos.asSharedFlow()

    init {
        observarPreferencias()
        observarSesion()
    }

    fun onEvento(evento: AjustesUiEvent) {
        when (evento) {
            AjustesUiEvent.AbrirDialogoRadio -> {
                _estado.update { it.copy(mostrarDialogoRadio = true) }
            }
            AjustesUiEvent.CerrarDialogoRadio -> {
                _estado.update { it.copy(mostrarDialogoRadio = false) }
            }
            is AjustesUiEvent.GuardarRadio -> {
                val radioValido = evento.radioKm.coerceIn(
                    ReglasDominio.RADIO_MINIMO_KM,
                    ReglasDominio.RADIO_MAXIMO_KM
                )
                viewModelScope.launch {
                    preferenciasRepository.actualizarRadioBusqueda(radioValido)
                    _estado.update { it.copy(mostrarDialogoRadio = false) }
                }
            }
            is AjustesUiEvent.CambiarModoTema -> {
                cambiarModoTema(evento.modoTema)
            }
            AjustesUiEvent.CerrarSesion -> {
                cerrarSesion()
            }
            AjustesUiEvent.LimpiarError -> {
                _estado.update { it.copy(mensajeError = null) }
            }
        }
    }

    private fun observarPreferencias() {
        viewModelScope.launch {
            preferenciasRepository.observarPreferencias().collect { prefs ->
                _estado.update {
                    it.copy(
                        radioBusquedaKm = prefs.radioBusqueda,
                        modoTema = prefs.modoTema
                    )
                }
            }
        }
    }

    private fun observarSesion() {
        viewModelScope.launch {
            autenticacionRepository.observarUsuarioActualId().collect { usuarioId ->
                val correo = if (usuarioId != null) {
                    autenticacionRepository.obtenerCorreoActual()
                } else {
                    null
                }
                _estado.update {
                    it.copy(
                        sesionActiva = usuarioId != null,
                        correoUsuario = correo
                    )
                }
            }
        }
    }

    private fun cambiarModoTema(modoTema: ModoTema) {
        viewModelScope.launch {
            preferenciasRepository.actualizarModoTema(modoTema)
        }
    }

    private fun cerrarSesion() {
        if (_estado.value.cerrandoSesion) return
        viewModelScope.launch {
            _estado.update { it.copy(cerrandoSesion = true, mensajeError = null) }
            when (val resultado = autenticacionRepository.cerrarSesion()) {
                is ResultadoDominio.Exito -> {
                    _estado.update { it.copy(cerrandoSesion = false) }
                    _efectos.emit(AjustesEfecto.SesionCerrada)
                }
                is ResultadoDominio.Fallo -> {
                    _estado.update {
                        it.copy(
                            cerrandoSesion = false,
                            mensajeError = resultado.error.aMensajeUsuario()
                        )
                    }
                }
            }
        }
    }
}
