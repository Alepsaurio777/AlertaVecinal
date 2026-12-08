package edu.itvo.alertavecinal.domain.multimedia

interface ProcesadorFoto {
    suspend fun comprimirDesdeUri(uriOrigen: String): String
    fun crearRutaTemporalCamara(): String
}
