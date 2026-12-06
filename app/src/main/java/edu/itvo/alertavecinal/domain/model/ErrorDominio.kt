package edu.itvo.alertavecinal.domain.model


sealed interface ErrorDominio {
    data class TituloInvalido(val minimo: Int, val maximo: Int) : ErrorDominio
    data class DescripcionInvalida(val minimo: Int, val maximo: Int) : ErrorDominio
    data object CoordenadasInvalidas : ErrorDominio
    data class RadioInvalido(val minimoKm: Int, val maximoKm: Int) : ErrorDominio
    data object SinSesion : ErrorDominio
    data object NoEsAutor : ErrorDominio
    data object TransicionEstadoInvalida : ErrorDominio
    data object SinConexion : ErrorDominio
    data object ErrorDesconocido : ErrorDominio
    data object IncidenciaNoEncontrada : ErrorDominio
    data object CredencialesInvalidas : ErrorDominio
    data object CorreoYaRegistrado : ErrorDominio
}