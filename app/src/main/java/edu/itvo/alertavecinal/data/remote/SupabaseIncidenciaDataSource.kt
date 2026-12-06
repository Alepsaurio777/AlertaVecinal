package edu.itvo.alertavecinal.data.remote

import edu.itvo.alertavecinal.data.contrato.EsquemaSupabase
import edu.itvo.alertavecinal.data.remote.dto.CrearIncidenciaRemotaDto
import edu.itvo.alertavecinal.data.remote.dto.IncidenciaRemotaDto
import edu.itvo.alertavecinal.data.remote.dto.ParametrosCercanasDto
import edu.itvo.alertavecinal.data.remote.dto.VotoIncidenciaDto
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.rpc
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import io.github.jan.supabase.storage.storage
import io.ktor.http.ContentType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.onCompletion

class SupabaseIncidenciaDataSource(
    private val supabase: SupabaseClient
) {

    suspend fun obtenerCercanas(
        latitud: Double,
        longitud: Double,
        radioMetros: Double,
        limite: Int = 100
    ): List<IncidenciaRemotaDto> {
        val parametros = ParametrosCercanasDto(
            latitud = latitud,
            longitud = longitud,
            radioMetros = radioMetros,
            limite = limite
        )
        return supabase.postgrest
            .rpc(EsquemaSupabase.Rpc.OBTENER_INCIDENCIAS_CERCANAS, parametros)
            .decodeList<IncidenciaRemotaDto>()
    }

    suspend fun obtenerPorId(incidenciaId: String): IncidenciaRemotaDto? {
        return supabase.postgrest[EsquemaSupabase.Tablas.INCIDENCIAS]
            .select {
                filter { eq(EsquemaSupabase.ColumnasIncidencia.ID, incidenciaId) }
            }
            .decodeSingleOrNull<IncidenciaRemotaDto>()
    }

    suspend fun crearIncidencia(dto: CrearIncidenciaRemotaDto): IncidenciaRemotaDto {
        return supabase.postgrest[EsquemaSupabase.Tablas.INCIDENCIAS]
            .insert(dto) { select() }
            .decodeSingle<IncidenciaRemotaDto>()
    }

    suspend fun actualizarEstado(incidenciaId: String, nuevoEstado: String) {
        supabase.postgrest[EsquemaSupabase.Tablas.INCIDENCIAS].update(
            { set(EsquemaSupabase.ColumnasIncidencia.ESTADO, nuevoEstado) }
        ) {
            filter { eq(EsquemaSupabase.ColumnasIncidencia.ID, incidenciaId) }
        }
    }

    suspend fun alternarVoto(incidenciaId: String, usuarioId: String): Boolean {
        val votosExistentes = supabase.postgrest[EsquemaSupabase.Tablas.VOTOS_INCIDENCIA]
            .select {
                filter {
                    eq(EsquemaSupabase.ColumnasVoto.INCIDENCIA_ID, incidenciaId)
                    eq(EsquemaSupabase.ColumnasVoto.USUARIO_ID, usuarioId)
                }
            }
            .decodeList<VotoIncidenciaDto>()

        return if (votosExistentes.isNotEmpty()) {
            supabase.postgrest[EsquemaSupabase.Tablas.VOTOS_INCIDENCIA].delete {
                filter {
                    eq(EsquemaSupabase.ColumnasVoto.INCIDENCIA_ID, incidenciaId)
                    eq(EsquemaSupabase.ColumnasVoto.USUARIO_ID, usuarioId)
                }
            }
            false
        } else {
            supabase.postgrest[EsquemaSupabase.Tablas.VOTOS_INCIDENCIA].insert(
                VotoIncidenciaDto(incidenciaId = incidenciaId, usuarioId = usuarioId)
            )
            true
        }
    }

    suspend fun subirFoto(
        usuarioId: String,
        incidenciaId: String,
        bytes: ByteArray,
        extension: String = EsquemaSupabase.Storage.EXTENSION_WEBP
    ): String {
        val extensionLimpia = extension.lowercase()
        val rutaRemota = "$usuarioId/$incidenciaId.$extensionLimpia"
        val tipoContenido = when (extensionLimpia) {
            "webp" -> ContentType("image", "webp")
            "jpg", "jpeg" -> ContentType.Image.JPEG
            else -> ContentType("image", "webp")
        }
        val bucket = supabase.storage.from(EsquemaSupabase.Storage.BUCKET_FOTOS)
        bucket.upload(path = rutaRemota, data = bytes) {
            upsert = true
            contentType = tipoContenido
        }
        return bucket.publicUrl(rutaRemota)
    }

    suspend fun observarCambiosIncidencias(): Flow<PostgresAction> {
        val canal = supabase.realtime.channel(EsquemaSupabase.Realtime.CANAL_INCIDENCIAS)
        val flujo = canal.postgresChangeFlow<PostgresAction>(
            schema = EsquemaSupabase.Realtime.ESQUEMA_PUBLICO
        ) {
            table = EsquemaSupabase.Tablas.INCIDENCIAS
        }
        canal.subscribe()
        return flujo.onCompletion {
            runCatching { canal.unsubscribe() }
        }
    }
}