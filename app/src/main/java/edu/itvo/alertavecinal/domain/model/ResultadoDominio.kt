package edu.itvo.alertavecinal.domain.model

// Clase generica que acepta cualquier tipo de dato (T)
// Dentro define las clases Exito y Fallo para resultados y errores.
sealed interface ResultadoDominio<out T> {
    data class Exito<T>(val datos: T) : ResultadoDominio<T>
    data class Fallo(val error: ErrorDominio) : ResultadoDominio<Nothing>
}