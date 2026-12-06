package edu.itvo.alertavecinal.data.contrato

/**
 * Constantes de persistencia local (Room, DataStore, WorkManager y compresion multimedia).
 * Centraliza nombres de tablas, claves de preferencias y limites operativos sin numeros magicos.
 */
object ConstantesLocales {

    object BaseDatos {
        const val NOMBRE = "alerta_vecinal.db"
        const val VERSION = 1
        const val TABLA_CACHE_INCIDENCIAS = "cache_incidencias"
        const val TABLA_REPORTES_PENDIENTES = "reportes_pendientes"
    }

    object Preferencias {
        const val ARCHIVO_DATASTORE = "preferencias_alerta_vecinal"
        const val CLAVE_RADIO_KM = "radio_busqueda_km"
        const val CLAVE_CATEGORIAS_VISIBLES = "categorias_visibles"
        const val CLAVE_MODO_TEMA = "modo_tema"
        const val RADIO_POR_DEFECTO_KM = 5
        const val TEMA_SISTEMA = "sistema"
    }

    object Sincronizacion {
        const val TRABAJO_UNICO = "sincronizar_reportes_pendientes"
        const val ETIQUETA_TRABAJO = "tag_sincronizar_reportes"
        const val MAX_REINTENTOS = 5
        const val ESPERA_INICIAL_SEGUNDOS = 30L
    }

    object Multimedia {
        const val SUBCARPETA_EVIDENCIAS = "evidencias_pendientes"
        const val SUBCARPETA_CAMARA_TEMPORAL = "fotos_camara"
        const val EXTENSION_WEBP = "webp"
        const val LADO_MAXIMO_PX = 1280
        const val CALIDAD_WEBP = 80
    }

    object MapaOaxaca {
        const val LATITUD_BASE = 17.0732
        const val LONGITUD_BASE = -96.7266
        const val ZOOM_INICIAL = 14.5
    }
}
