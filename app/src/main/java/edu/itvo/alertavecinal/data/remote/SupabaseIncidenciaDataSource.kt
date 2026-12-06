package edu.itvo.alertavecinal.data.remote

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
import kotlinx.coroutines.flow.Flow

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
            .rpc(FUNCION_CERCANAS, parametros)
            .decodeList<IncidenciaRemotaDto>()
    }

    suspend fun crearIncidencia(dto: CrearIncidenciaRemotaDto): IncidenciaRemotaDto {
        return supabase.postgrest[TABLA_INCIDENCIAS]
            .insert(dto) { select() }
            .decodeSingle<IncidenciaRemotaDto>()
    }

    suspend fun actualizarEstado(incidenciaId: String, nuevoEstado: String) {
        supabase.postgrest[TABLA_INCIDENCIAS].update(
            { set("estado", nuevoEstado) }
        ) {
            filter { eq("id", incidenciaId) }
        }
    }

    suspend fun alternarVoto(incidenciaId: String, usuarioId: String): Boolean {
        val votosExistentes = supabase.postgrest[TABLA_VOTOS]
            .select {
                filter {
                    eq("incidencia_id", incidenciaId)
                    eq("usuario_id", usuarioId)
                }
            }
            .decodeList<VotoIncidenciaDto>()

        return if (votosExistentes.isNotEmpty()) {
            supabase.postgrest[TABLA_VOTOS].delete {
                filter {
                    eq("incidencia_id", incidenciaId)
                    eq("usuario_id", usuarioId)
                }
            }
            false
        } else {
            supabase.postgrest[TABLA_VOTOS].insert(
                VotoIncidenciaDto(incidenciaId = incidenciaId, usuarioId = usuarioId)
            )
            true
        }
    }

    suspend fun subirFoto(
        usuarioId: String,
        incidenciaId: String,
        bytes: ByteArray,
        extension: String = "webp"
    ): String {
        val rutaRemota = "$usuarioId/$incidenciaId.$extension"
        val bucket = supabase.storage.from(BUCKET_FOTOS)
        bucket.upload(path = rutaRemota, data = bytes) {
            upsert = true
        }
        return bucket.publicUrl(rutaRemota)
    }

    suspend fun observarCambiosIncidencias(): Flow<PostgresAction> {
        val canal = supabase.realtime.channel(CANAL_INCIDENCIAS)
        val flujo = canal.postgresChangeFlow<PostgresAction>(schema = "public") {
            table = TABLA_INCIDENCIAS
        }
        canal.subscribe()
        return flujo
    }

    private companion object {
        const val TABLA_INCIDENCIAS = "incidencias"
        const val TABLA_VOTOS = "votos_incidencia"
        const val FUNCION_CERCANAS = "obtener_incidencias_cercanas"
        const val BUCKET_FOTOS = "fotos-incidencias"
        const val CANAL_INCIDENCIAS = "incidencias-en-vivo"
    }
}