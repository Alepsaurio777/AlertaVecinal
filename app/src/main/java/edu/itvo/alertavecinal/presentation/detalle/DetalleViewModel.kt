package edu.itvo.alertavecinal.presentation.detalle

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import edu.itvo.alertavecinal.domain.model.ErrorDominio
import edu.itvo.alertavecinal.domain.model.EstadoIncidencia
import edu.itvo.alertavecinal.domain.model.ResultadoDominio
import edu.itvo.alertavecinal.domain.repository.AutenticacionRepository
import edu.itvo.alertavecinal.domain.repository.IncidenciaRepository
import edu.itvo.alertavecinal.domain.usecase.AlternarVotoUseCase
import edu.itvo.alertavecinal.domain.usecase.CambiarEstadoIncidenciaUseCase
import edu.itvo.alertavecinal.presentation.mapper.aMensajeUsuario
import edu.itvo.alertavecinal.presentation.navigation.Ruta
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
class DetalleViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val incidenciaRepository: IncidenciaRepository,
    private val alternarVotoUseCase: AlternarVotoUseCase,
    private val cambiarEstadoUseCase: CambiarEstadoIncidenciaUseCase,
    private val autenticacionRepository: AutenticacionRepository
) : ViewModel() {

    private val incidenciaId: String = savedStateHandle.toRoute<Ruta.Detalle>().incidenciaId

    private val _estado = MutableStateFlow(DetalleUiState())
    val estado: StateFlow<DetalleUiState> = _estado.asStateFlow()

    private val _efectos = MutableSharedFlow<DetalleEfecto>()
    val efectos: SharedFlow<DetalleEfecto> = _efectos.asSharedFlow()

    init {
        observarReporte()
        observarSesion()
    }

    fun onEvento(evento: DetalleUiEvent) {
        when (evento) {
            DetalleUiEvent.AlternarVoto -> alternarVoto()
            is DetalleUiEvent.CambiarEstado -> cambiarEstado(evento.nuevoEstado)
            DetalleUiEvent.LimpiarMensajes -> {
                _estado.update { it.copy(mensajeError = null, mensajeInfo = null) }
            }
        }
    }

    private fun observarReporte() {
        viewModelScope.launch {
            incidenciaRepository.observarIncidenciaPorId(incidenciaId).collect { reporte ->
                _estado.update {
                    it.copy(
                        reporte = reporte,
                        cargando = false
                    )
                }
            }
        }
    }

    private fun observarSesion() {
        viewModelScope.launch {
            autenticacionRepository.observarUsuarioActualId().collect { usuarioId ->
                _estado.update { it.copy(usuarioActualId = usuarioId) }
            }
        }
    }

    private fun alternarVoto() {
        val actual = _estado.value
        if (actual.procesandoVoto) return

        viewModelScope.launch {
            _estado.update { it.copy(procesandoVoto = true, mensajeError = null, mensajeInfo = null) }
            when (val resultado = alternarVotoUseCase(incidenciaId)) {
                is ResultadoDominio.Exito -> {
                    _estado.update { it.copy(procesandoVoto = false) }
                }
                is ResultadoDominio.Fallo -> {
                    _estado.update { it.copy(procesandoVoto = false) }
                    if (resultado.error == ErrorDominio.SinSesion) {
                        _efectos.emit(DetalleEfecto.RequiereLogin)
                    } else {
                        _estado.update { it.copy(mensajeError = resultado.error.aMensajeUsuario()) }
                    }
                }
            }
        }
    }

    private fun cambiarEstado(nuevoEstado: EstadoIncidencia) {
        val actual = _estado.value
        if (actual.procesandoEstado) return

        viewModelScope.launch {
            _estado.update { it.copy(procesandoEstado = true, mensajeError = null, mensajeInfo = null) }
            when (val resultado = cambiarEstadoUseCase(incidenciaId, nuevoEstado)) {
                is ResultadoDominio.Exito -> {
                    val texto = if (nuevoEstado == EstadoIncidencia.RESUELTO) {
                        "Incidencia marcada como resuelta."
                    } else {
                        "Incidencia actualizada a en revisión."
                    }
                    _estado.update { it.copy(procesandoEstado = false, mensajeInfo = texto) }
                }
                is ResultadoDominio.Fallo -> {
                    _estado.update { it.copy(procesandoEstado = false) }
                    if (resultado.error == ErrorDominio.SinSesion) {
                        _efectos.emit(DetalleEfecto.RequiereLogin)
                    } else {
                        _estado.update { it.copy(mensajeError = resultado.error.aMensajeUsuario()) }
                    }
                }
            }
        }
    }
}
