package edu.itvo.alertavecinal.presentation.nuevo

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import edu.itvo.alertavecinal.data.multimedia.CompresorImagenWebp
import edu.itvo.alertavecinal.domain.model.EstadoSincronizacion
import edu.itvo.alertavecinal.domain.model.ResultadoDominio
import edu.itvo.alertavecinal.domain.model.SolicitudCrearReporte
import edu.itvo.alertavecinal.domain.reglas.ReglasDominio
import edu.itvo.alertavecinal.domain.sensor.RastreadorUbicacion
import edu.itvo.alertavecinal.domain.usecase.CrearReporteUseCase
import edu.itvo.alertavecinal.presentation.mapper.aMensajeUsuario
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

@HiltViewModel
class NuevoReporteViewModel @Inject constructor(
    private val crearReporteUseCase: CrearReporteUseCase,
    private val rastreadorUbicacion: RastreadorUbicacion,
    private val compresorImagenWebp: CompresorImagenWebp
) : ViewModel() {

    private val _estado = MutableStateFlow(NuevoReporteUiState())
    val estado: StateFlow<NuevoReporteUiState> = _estado.asStateFlow()

    private val _efectos = MutableSharedFlow<NuevoReporteEfecto>()
    val efectos: SharedFlow<NuevoReporteEfecto> = _efectos.asSharedFlow()

    init {
        detectarUbicacionActual()
    }

    fun crearArchivoTemporalCamara(): File = compresorImagenWebp.crearArchivoTemporalCamara()

    fun onEvento(evento: NuevoReporteUiEvent) {
        when (evento) {
            is NuevoReporteUiEvent.SeleccionarCategoria -> {
                _estado.update { it.copy(categoria = evento.categoria, mensajeError = null) }
            }
            is NuevoReporteUiEvent.ProcesarFotoUri -> {
                comprimirFoto(evento.uri)
            }
            NuevoReporteUiEvent.QuitarFoto -> {
                _estado.value.rutaFotoComprimida?.let { ruta ->
                    runCatching { File(ruta).delete() }
                }
                _estado.update { it.copy(rutaFotoComprimida = null, mensajeError = null) }
            }
            NuevoReporteUiEvent.DetectarUbicacion -> {
                detectarUbicacionActual()
            }
            is NuevoReporteUiEvent.CambiarTitulo -> {
                if (evento.valor.length <= ReglasDominio.TITULO_MAXIMO) {
                    _estado.update { it.copy(titulo = evento.valor, mensajeError = null) }
                }
            }
            is NuevoReporteUiEvent.CambiarDescripcion -> {
                if (evento.valor.length <= ReglasDominio.DESCRIPCION_MAXIMA) {
                    _estado.update { it.copy(descripcion = evento.valor, mensajeError = null) }
                }
            }
            is NuevoReporteUiEvent.CambiarReferencia -> {
                _estado.update { it.copy(referenciaDireccion = evento.valor) }
            }
            NuevoReporteUiEvent.SiguientePaso -> avanzarPaso()
            NuevoReporteUiEvent.PasoAnterior -> retrocederPaso()
            NuevoReporteUiEvent.Publicar -> publicarReporte()
            NuevoReporteUiEvent.LimpiarError -> _estado.update { it.copy(mensajeError = null) }
        }
    }

    private fun detectarUbicacionActual() {
        viewModelScope.launch {
            _estado.update { it.copy(buscandoUbicacion = true) }
            val punto = rastreadorUbicacion.obtenerUbicacionActual()
            _estado.update { actual ->
                if (punto != null) {
                    actual.copy(
                        ubicacion = punto,
                        ubicacionDetectadaGps = true,
                        buscandoUbicacion = false
                    )
                } else {
                    actual.copy(buscandoUbicacion = false)
                }
            }
        }
    }

    private fun comprimirFoto(uri: Uri) {
        viewModelScope.launch {
            _estado.update { it.copy(comprimiendoFoto = true, mensajeError = null) }
            val rutaAnterior = _estado.value.rutaFotoComprimida
            try {
                val archivoWebp = compresorImagenWebp.comprimirDesdeUri(uri)
                if (rutaAnterior != null && rutaAnterior != archivoWebp.absolutePath) {
                    runCatching { File(rutaAnterior).delete() }
                }
                _estado.update {
                    it.copy(
                        rutaFotoComprimida = archivoWebp.absolutePath,
                        comprimiendoFoto = false
                    )
                }
            } catch (_: Exception) {
                _estado.update {
                    it.copy(
                        comprimiendoFoto = false,
                        mensajeError = "No se pudo procesar la fotografía seleccionada. Intenta con otra."
                    )
                }
            }
        }
    }

    private fun avanzarPaso() {
        val actual = _estado.value
        if (actual.comprimiendoFoto || actual.enviando) return

        when (actual.paso) {
            1 -> _estado.update { it.copy(paso = 2, mensajeError = null) }
            2 -> {
                val solicitudParcial = construirSolicitud(actual)
                val error = ReglasDominio.validarSolicitud(solicitudParcial)
                if (error != null) {
                    _estado.update { it.copy(mensajeError = error.aMensajeUsuario()) }
                } else {
                    _estado.update { it.copy(paso = 3, mensajeError = null) }
                }
            }
        }
    }

    private fun retrocederPaso() {
        val actual = _estado.value
        if (actual.enviando) return

        if (actual.paso > 1) {
            _estado.update { it.copy(paso = actual.paso - 1, mensajeError = null) }
        } else {
            viewModelScope.launch {
                _efectos.emit(NuevoReporteEfecto.Salir)
            }
        }
    }

    private fun publicarReporte() {
        val actual = _estado.value
        if (actual.enviando || actual.comprimiendoFoto) return

        val solicitud = construirSolicitud(actual)
        viewModelScope.launch {
            _estado.update { it.copy(enviando = true, mensajeError = null) }
            when (val resultado = crearReporteUseCase(solicitud)) {
                is ResultadoDominio.Exito -> {
                    _estado.update { it.copy(enviando = false) }
                    val esPendiente = resultado.datos.estadoSincronizacion != EstadoSincronizacion.SINCRONIZADO
                    _efectos.emit(NuevoReporteEfecto.ReporteCreado(pendienteOffline = esPendiente))
                }
                is ResultadoDominio.Fallo -> {
                    _estado.update {
                        it.copy(
                            enviando = false,
                            mensajeError = resultado.error.aMensajeUsuario()
                        )
                    }
                }
            }
        }
    }

    private fun construirSolicitud(actual: NuevoReporteUiState): SolicitudCrearReporte {
        return SolicitudCrearReporte(
            titulo = actual.titulo.trim(),
            descripcion = actual.descripcion.trim(),
            categoria = actual.categoria,
            ubicacion = actual.ubicacion,
            referenciaDireccion = actual.referenciaDireccion.trim().takeIf { it.isNotEmpty() },
            rutaFotoLocal = actual.rutaFotoComprimida
        )
    }
}
