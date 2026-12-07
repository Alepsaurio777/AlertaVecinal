package edu.itvo.alertavecinal.presentation.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import edu.itvo.alertavecinal.domain.model.ModoTema
import edu.itvo.alertavecinal.domain.repository.PreferenciasRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val preferenciasRepository: PreferenciasRepository
) : ViewModel() {

    val modoTema: StateFlow<ModoTema> = preferenciasRepository
        .observarPreferencias()
        .map { it.modoTema }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = ModoTema.SISTEMA
        )

    fun cambiarModoTema(nuevoModo: ModoTema) {
        viewModelScope.launch {
            preferenciasRepository.actualizarModoTema(nuevoModo)
        }
    }
}
