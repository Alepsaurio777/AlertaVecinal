package edu.itvo.alertavecinal.presentation.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import edu.itvo.alertavecinal.domain.model.ModoTema
import edu.itvo.alertavecinal.domain.repository.AutenticacionRepository
import edu.itvo.alertavecinal.domain.repository.PreferenciasRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val preferenciasRepository: PreferenciasRepository,
    private val autenticacionRepository: AutenticacionRepository
) : ViewModel() {

    val modoTema: StateFlow<ModoTema> = preferenciasRepository
        .observarPreferencias()
        .map { it.modoTema }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = ModoTema.SISTEMA
        )

    val correoUsuario: StateFlow<String?> = autenticacionRepository
        .observarUsuarioActualId()
        .map { usuarioId ->
            if (usuarioId == null) null else autenticacionRepository.obtenerCorreoActual()
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = null
        )

    fun cambiarModoTema(nuevoModo: ModoTema) {
        viewModelScope.launch {
            preferenciasRepository.actualizarModoTema(nuevoModo)
        }
    }
}
