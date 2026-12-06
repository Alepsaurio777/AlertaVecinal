package edu.itvo.alertavecinal.data.remote

import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import java.io.IOException

/**
 * Determina si una excepcion corresponde a perdida de conectividad o fallo de transporte HTTP.
 */
internal fun Throwable.esErrorDeRed(): Boolean {
    var actual: Throwable? = this
    while (actual != null) {
        if (actual is IOException || actual is HttpRequestException) {
            return true
        }
        actual = actual.cause
    }
    return false
}

/**
 * Detecta conflicto de clave primaria duplicada (PostgreSQL 23505 / HTTP 409)
 * para considerar idempotentes los reintentos de envio con el mismo UUID.
 */
internal fun Throwable.esConflictoDuplicado(): Boolean {
    if (this is RestException && statusCode == 409) return true
    val texto = message.orEmpty().lowercase()
    return "23505" in texto || "duplicate key" in texto
}
