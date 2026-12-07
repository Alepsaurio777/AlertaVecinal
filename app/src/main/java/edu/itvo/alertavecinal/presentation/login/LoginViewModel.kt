package edu.itvo.alertavecinal.presentation.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import edu.itvo.alertavecinal.domain.model.ResultadoDominio
import edu.itvo.alertavecinal.domain.repository.AutenticacionRepository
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
class LoginViewModel @Inject constructor(
    private val autenticacionRepository: AutenticacionRepository
) : ViewModel() {

    private val _estado = MutableStateFlow(LoginUiState())
    val estado: StateFlow<LoginUiState> = _estado.asStateFlow()

    private val _efectos = MutableSharedFlow<LoginEfecto>()
    val efectos: SharedFlow<LoginEfecto> = _efectos.asSharedFlow()

    fun onEvento(evento: LoginUiEvent) {
        when (evento) {
            is LoginUiEvent.CambiarModo -> {
                _estado.update {
                    it.copy(
                        modo = evento.modo,
                        mensajeError = null,
                        mensajeInfo = null
                    )
                }
            }
            is LoginUiEvent.CambiarCorreo -> {
                _estado.update {
                    it.copy(correo = evento.valor, mensajeError = null)
                }
            }
            is LoginUiEvent.CambiarContrasena -> {
                _estado.update {
                    it.copy(contrasena = evento.valor, mensajeError = null)
                }
            }
            LoginUiEvent.AlternarMostrarContrasena -> {
                _estado.update { it.copy(mostrarContrasena = !it.mostrarContrasena) }
            }
            LoginUiEvent.Enviar -> enviarFormulario()
        }
    }

    private fun enviarFormulario() {
        val actual = _estado.value
        if (actual.cargando) return

        val correoLimpio = actual.correo.trim()
        if (!esCorreoValido(correoLimpio)) {
            _estado.update {
                it.copy(mensajeError = "Ingresa un correo electrónico válido.", mensajeInfo = null)
            }
            return
        }
        if (actual.contrasena.length < CONTRASENA_MINIMA) {
            _estado.update {
                it.copy(
                    mensajeError = "La contraseña debe tener al menos $CONTRASENA_MINIMA caracteres.",
                    mensajeInfo = null
                )
            }
            return
        }

        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, mensajeError = null, mensajeInfo = null) }

            val resultado = when (actual.modo) {
                ModoAcceso.INICIAR_SESION ->
                    autenticacionRepository.iniciarSesion(correoLimpio, actual.contrasena)
                ModoAcceso.CREAR_CUENTA ->
                    autenticacionRepository.registrarse(correoLimpio, actual.contrasena)
            }

            when (resultado) {
                is ResultadoDominio.Exito -> {
                    val usuarioActivo = autenticacionRepository.obtenerUsuarioActualId()
                    _estado.update { it.copy(cargando = false) }
                    if (actual.modo == ModoAcceso.CREAR_CUENTA && usuarioActivo == null) {
                        _estado.update {
                            it.copy(
                                modo = ModoAcceso.INICIAR_SESION,
                                contrasena = "",
                                mensajeInfo = "Cuenta creada. Revisa tu correo para confirmarla y luego inicia sesión."
                            )
                        }
                    } else {
                        _efectos.emit(LoginEfecto.AccesoExitoso)
                    }
                }
                is ResultadoDominio.Fallo -> {
                    _estado.update {
                        it.copy(
                            cargando = false,
                            mensajeError = resultado.error.aMensajeUsuario()
                        )
                    }
                }
            }
        }
    }

    private fun esCorreoValido(correo: String): Boolean {
        val arroba = correo.indexOf('@')
        val punto = correo.lastIndexOf('.')
        return arroba > 0 && punto > arroba + 1 && punto < correo.lastIndex
    }

    private companion object {
        const val CONTRASENA_MINIMA = 6
    }
}
