package edu.itvo.alertavecinal.presentation.mapper

import edu.itvo.alertavecinal.domain.model.ErrorDominio

/**
 * Traduce los errores puros del dominio a mensajes claros para el usuario final.
 */
fun ErrorDominio.aMensajeUsuario(): String = when (this) {
    is ErrorDominio.TituloInvalido ->
        "El título debe tener entre $minimo y $maximo caracteres."
    is ErrorDominio.DescripcionInvalida ->
        "La descripción debe tener entre $minimo y $maximo caracteres."
    ErrorDominio.CoordenadasInvalidas ->
        "La ubicación seleccionada no es válida."
    is ErrorDominio.RadioInvalido ->
        "El radio de búsqueda debe estar entre $minimoKm y $maximoKm km."
    ErrorDominio.SinSesion ->
        "Inicia sesión para realizar esta acción."
    ErrorDominio.NoEsAutor ->
        "Solo el autor del reporte puede cambiar su estado."
    ErrorDominio.TransicionEstadoInvalida ->
        "No se puede cambiar al estado seleccionado."
    ErrorDominio.SinConexion ->
        "Sin conexión a internet. Intenta de nuevo cuando recuperes señal."
    ErrorDominio.IncidenciaNoEncontrada ->
        "No se encontró el reporte solicitado."
    ErrorDominio.CredencialesInvalidas ->
        "Correo o contraseña incorrectos."
    ErrorDominio.CorreoYaRegistrado ->
        "Ese correo ya está registrado. Prueba iniciar sesión."
    ErrorDominio.ErrorDesconocido ->
        "Ocurrió un error inesperado. Intenta nuevamente."
}
