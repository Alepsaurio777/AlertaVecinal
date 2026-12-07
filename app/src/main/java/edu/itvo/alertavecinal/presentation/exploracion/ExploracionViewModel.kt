package edu.itvo.alertavecinal.presentation.exploracion

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import edu.itvo.alertavecinal.domain.model.CategoriaIncidencia
import edu.itvo.alertavecinal.domain.model.ErrorDominio
import edu.itvo.alertavecinal.domain.model.PuntoGeo
import edu.itvo.alertavecinal.domain.model.ResultadoDominio
import edu.itvo.alertavecinal.domain.reglas.ReglasDominio
import edu.itvo.alertavecinal.domain.repository.IncidenciaRepository
import edu.itvo.alertavecinal.domain.repository.PreferenciasRepository
import edu.itvo.alertavecinal.domain.sensor.RastreadorUbicacion
import edu.itvo.alertavecinal.domain.usecase.ObservarIncidenciasCercanasUseCase
import edu.itvo.alertavecinal.domain.usecase.RefrescarIncidenciasUseCase
import edu.itvo.alertavecinal.presentation.mapper.aMensajeUsuario
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
@HiltViewModel
class ExploracionViewModel @Inject constructor(
    private val observarIncidenciasCercanas: ObservarIncidenciasCercanasUseCase,
    private val refrescarIncidencias: RefrescarIncidenciasUseCase,
    private val preferenciasRepository: PreferenciasRepository,
    private val rastreadorUbicacion: RastreadorUbicacion,
    private val incidenciaRepository: IncidenciaRepository
) : ViewModel() {

    private val _estado = MutableStateFlow(ExploracionUiState())
    val estado: StateFlow<ExploracionUiState> = _estado.asStateFlow()

    private val centroFlow = MutableStateFlow(_estado.value.centro)
    private var jobUbicacion: Job? = null

    init {
        observarPreferenciasYReportes()
        observarCambiosParaRefrescar()
        observarRealtime()
    }

    fun onEvento(evento: ExploracionUiEvent) {
        when (evento) {
            is ExploracionUiEvent.CambiarPestana -> {
                _estado.update { it.copy(pestana = evento.pestana) }
            }
            is ExploracionUiEvent.SeleccionarReporte -> {
                _estado.update { it.copy(reporteSeleccionado = evento.reporte) }
            }
            ExploracionUiEvent.AbrirFiltros -> {
                _estado.update { it.copy(mostrarFiltros = true) }
            }
            ExploracionUiEvent.CerrarFiltros -> {
                _estado.update { it.copy(mostrarFiltros = false) }
            }
            is ExploracionUiEvent.AplicarFiltros -> {
                viewModelScope.launch {
                    preferenciasRepository.actualizarRadioBusqueda(evento.radioKm)
                    preferenciasRepository.actualizarCategoriasVisibles(evento.categorias)
                    _estado.update { it.copy(mostrarFiltros = false) }
                }
            }
            ExploracionUiEvent.RestablecerFiltros -> {
                viewModelScope.launch {
                    preferenciasRepository.actualizarRadioBusqueda(ReglasDominio.RADIO_POR_DEFECTO_KM)
                    preferenciasRepository.actualizarCategoriasVisibles(CategoriaIncidencia.entries.toSet())
                }
            }
            ExploracionUiEvent.Refrescar -> {
                refrescarZonaActual()
            }
            ExploracionUiEvent.CentrarEnMiUbicacion -> {
                solicitarCentrarEnUbicacionActual()
            }
            is ExploracionUiEvent.PermisoUbicacionResultado -> {
                _estado.update { it.copy(permisoUbicacionConcedido = evento.concedido) }
                if (evento.concedido) {
                    iniciarEscuchaGps()
                }
            }
            ExploracionUiEvent.LimpiarError -> {
                _estado.update { it.copy(mensajeError = null) }
            }
        }
    }

    private fun observarPreferenciasYReportes() {
        viewModelScope.launch {
            preferenciasRepository.observarPreferencias().collect { prefs ->
                _estado.update {
                    it.copy(
                        radioKm = prefs.radioBusqueda,
                        categoriasVisibles = prefs.categoriasVisibles
                    )
                }
            }
        }

        viewModelScope.launch {
            combine(
                centroFlow,
                preferenciasRepository.observarPreferencias()
            ) { centro, prefs ->
                Triple(centro, prefs.radioBusqueda, prefs.categoriasVisibles)
            }.flatMapLatest { (centro, radioKm, categorias) ->
                observarIncidenciasCercanas(
                    centro = centro,
                    radioKm = radioKm,
                    categorias = categorias
                )
            }.collect { lista ->
                _estado.update { actual ->
                    val seleccionadoActualizado = actual.reporteSeleccionado?.let { sel ->
                        lista.firstOrNull { it.id == sel.id }
                    }
                    actual.copy(
                        reportes = lista,
                        reporteSeleccionado = seleccionadoActualizado
                    )
                }
            }
        }
    }

    private fun observarCambiosParaRefrescar() {
        viewModelScope.launch {
            combine(
                centroFlow,
                preferenciasRepository.observarPreferencias().map { it.radioBusqueda }
            ) { centro, radioKm ->
                centro to radioKm
            }
                .distinctUntilChanged()
                .debounce(350L)
                .collect { (centro, radioKm) ->
                    ejecutarRefresco(centro, radioKm)
                }
        }
    }

    private fun observarRealtime() {
        viewModelScope.launch {
            incidenciaRepository.observarCambiosRemotos().collect {
                refrescarZonaActual()
            }
        }
    }

    private fun iniciarEscuchaGps() {
        solicitarCentrarEnUbicacionActual()

        jobUbicacion?.cancel()
        jobUbicacion = viewModelScope.launch {
            rastreadorUbicacion.observarUbicacion().collect { punto ->
                actualizarCentro(punto, centrarMapa = false)
            }
        }
    }

    private fun solicitarCentrarEnUbicacionActual() {
        viewModelScope.launch {
            val punto = rastreadorUbicacion.obtenerUbicacionActual()
            if (punto != null) {
                actualizarCentro(punto, centrarMapa = true)
            } else {
                _estado.update { it.copy(triggerCentrarMapa = it.triggerCentrarMapa + 1) }
            }
        }
    }

    private fun actualizarCentro(punto: PuntoGeo, centrarMapa: Boolean) {
        centroFlow.value = punto
        _estado.update { actual ->
            actual.copy(
                centro = punto,
                ubicacionUsuarioDetectada = true,
                triggerCentrarMapa = if (centrarMapa) {
                    actual.triggerCentrarMapa + 1
                } else {
                    actual.triggerCentrarMapa
                }
            )
        }
    }

    private fun refrescarZonaActual() {
        val actual = _estado.value
        viewModelScope.launch {
            ejecutarRefresco(actual.centro, actual.radioKm)
        }
    }

    private suspend fun ejecutarRefresco(centro: PuntoGeo, radioKm: Int) {
        _estado.update { it.copy(cargando = true) }
        when (val resultado = refrescarIncidencias(centro = centro, radioKm = radioKm)) {
            is ResultadoDominio.Exito -> {
                _estado.update {
                    it.copy(
                        cargando = false,
                        sinConexion = false,
                        mensajeError = null
                    )
                }
            }
            is ResultadoDominio.Fallo -> {
                val esSinRed = resultado.error == ErrorDominio.SinConexion
                _estado.update {
                    it.copy(
                        cargando = false,
                        sinConexion = esSinRed,
                        mensajeError = if (esSinRed) null else resultado.error.aMensajeUsuario()
                    )
                }
            }
        }
    }
}
