package edu.itvo.alertavecinal.domain.reglas

import edu.itvo.alertavecinal.domain.model.ErrorDominio
import edu.itvo.alertavecinal.domain.model.EstadoIncidencia
import edu.itvo.alertavecinal.domain.model.PuntoGeo
import edu.itvo.alertavecinal.domain.model.ReporteIncidencia
import edu.itvo.alertavecinal.domain.model.SolicitudCrearReporte

object ReglasDominio {

    const val TITULO_MINIMO = 5
    const val TITULO_MAXIMO = 100
    const val DESCRIPCION_MINIMA = 10
    const val DESCRIPCION_MAXIMA = 500
    const val RADIO_MINIMO_KM = 1
    const val RADIO_MAXIMO_KM = 20
    const val RADIO_POR_DEFECTO_KM = 5
    const val VOTOS_PARA_EN_REVISION = 2

    // Funcion que acepta un objeto de tipo SolicitudCrearRerporte. Devuelve un tipo de objeto ErrorDominio
        fun validarSolicitud(solicitud: SolicitudCrearReporte): ErrorDominio? {
        val tituloLimpio = solicitud.titulo.trim()
        // Condicion, si la longitud del titulo NO entra en el rango
        if (tituloLimpio.length !in TITULO_MINIMO..TITULO_MAXIMO) {
            return ErrorDominio.TituloInvalido(TITULO_MINIMO, TITULO_MAXIMO)
        }

        val descripcionLimpia = solicitud.descripcion.trim()
        if (descripcionLimpia.length !in DESCRIPCION_MINIMA..DESCRIPCION_MAXIMA) {
            return ErrorDominio.DescripcionInvalida(DESCRIPCION_MINIMA, DESCRIPCION_MAXIMA)
        }

        return validarCoordenadas(solicitud.ubicacion)
    }
    // Estandar de coordenadas gps
    fun validarCoordenadas(ubicacion: PuntoGeo): ErrorDominio? {
        val latitudValida = ubicacion.latitud in -90.0..90.0
        val longitudValida = ubicacion.longitud in -180.0..180.0
        return if (latitudValida && longitudValida) null else ErrorDominio.CoordenadasInvalidas
    }

    fun validarRadio(radioKm: Int): ErrorDominio? {
        return if (radioKm in RADIO_MINIMO_KM..RADIO_MAXIMO_KM) {
            null
        } else {
            ErrorDominio.RadioInvalido(RADIO_MINIMO_KM, RADIO_MAXIMO_KM)
        }
    }

    fun esTransicionValida(actual: EstadoIncidencia, nuevo: EstadoIncidencia): Boolean {
        return when (actual) {
            EstadoIncidencia.PENDIENTE ->
                nuevo == EstadoIncidencia.EN_REVISION || nuevo == EstadoIncidencia.RESUELTO
            EstadoIncidencia.EN_REVISION ->
                nuevo == EstadoIncidencia.RESUELTO
            EstadoIncidencia.RESUELTO ->
                false
        }
    }

    fun validarCambioEstado(
        reporte: ReporteIncidencia,
        usuarioActualId: String,
        nuevoEstado: EstadoIncidencia
    ): ErrorDominio? {
        if (reporte.autorId != usuarioActualId) {
            return ErrorDominio.NoEsAutor
        }
        if (!esTransicionValida(reporte.estado, nuevoEstado)) {
            return ErrorDominio.TransicionEstadoInvalida
        }
        return null
    }
}