package edu.itvo.alertavecinal.data.contrato

/**
 * Contrato centralizado de nombres de tablas, columnas, RPC y Storage en Supabase.
 * Evita cadenas dispersas en la capa data y mantiene sincronia 1 a 1 con 001_esquema_inicial.sql.
 */
object EsquemaSupabase {

    object Tablas {
        const val INCIDENCIAS = "incidencias"
        const val VOTOS_INCIDENCIA = "votos_incidencia"
    }

    object ColumnasIncidencia {
        const val ID = "id"
        const val AUTOR_ID = "autor_id"
        const val TITULO = "titulo"
        const val DESCRIPCION = "descripcion"
        const val CATEGORIA = "categoria"
        const val ESTADO = "estado"
        const val LATITUD = "latitud"
        const val LONGITUD = "longitud"
        const val REFERENCIA_DIRECCION = "referencia_direccion"
        const val RUTA_FOTO = "ruta_foto"
        const val TOTAL_VOTOS = "total_votos"
        const val USUARIO_VOTO = "usuario_voto"
        const val DISTANCIA_METROS = "distancia_metros"
        const val CREADO_EN = "creado_en"
        const val ACTUALIZADO_EN = "actualizado_en"
    }

    object ColumnasVoto {
        const val INCIDENCIA_ID = "incidencia_id"
        const val USUARIO_ID = "usuario_id"
        const val CREADO_EN = "creado_en"
    }

    object Rpc {
        const val OBTENER_INCIDENCIAS_CERCANAS = "obtener_incidencias_cercanas"
        const val PARAM_LATITUD = "p_latitud"
        const val PARAM_LONGITUD = "p_longitud"
        const val PARAM_RADIO_METROS = "p_radio_metros"
        const val PARAM_CATEGORIA = "p_categoria"
        const val PARAM_ESTADO = "p_estado"
        const val PARAM_LIMITE = "p_limite"
    }

    object Storage {
        const val BUCKET_FOTOS = "fotos-incidencias"
        const val EXTENSION_WEBP = "webp"

        fun rutaFotoEvidencia(autorId: String, incidenciaId: String): String =
            "$autorId/$incidenciaId.$EXTENSION_WEBP"
    }

    object Realtime {
        const val ESQUEMA_PUBLICO = "public"
        const val CANAL_INCIDENCIAS = "canal-incidencias-en-vivo"
    }
}
