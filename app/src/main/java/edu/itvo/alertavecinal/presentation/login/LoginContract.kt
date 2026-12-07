package edu.itvo.alertavecinal.presentation.login

enum class ModoAcceso {
    INICIAR_SESION,
    CREAR_CUENTA
}

data class LoginUiState(
    val modo: ModoAcceso = ModoAcceso.INICIAR_SESION,
    val correo: String = "",
    val contrasena: String = "",
    val mostrarContrasena: Boolean = false,
    val cargando: Boolean = false,
    val mensajeError: String? = null,
    val mensajeInfo: String? = null
)

sealed interface LoginUiEvent {
    data class CambiarModo(val modo: ModoAcceso) : LoginUiEvent
    data class CambiarCorreo(val valor: String) : LoginUiEvent
    data class CambiarContrasena(val valor: String) : LoginUiEvent
    data object AlternarMostrarContrasena : LoginUiEvent
    data object Enviar : LoginUiEvent
}

sealed interface LoginEfecto {
    data object AccesoExitoso : LoginEfecto
}
