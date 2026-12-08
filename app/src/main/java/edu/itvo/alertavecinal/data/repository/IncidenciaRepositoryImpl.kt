package edu.itvo.alertavecinal.data.repository

import android.util.Log
import edu.itvo.alertavecinal.data.contrato.EsquemaSupabase
import edu.itvo.alertavecinal.data.local.dao.IncidenciaDao
import edu.itvo.alertavecinal.data.local.entity.IncidenciaEntity
import edu.itvo.alertavecinal.data.mapper.toCrearDto
import edu.itvo.alertavecinal.data.mapper.toDomain
import edu.itvo.alertavecinal.data.mapper.toEntity
import edu.itvo.alertavecinal.data.remote.SupabaseIncidenciaDataSource
import edu.itvo.alertavecinal.data.remote.esConflictoDuplicado
import edu.itvo.alertavecinal.data.remote.esErrorDeRed
import edu.itvo.alertavecinal.data.sync.ProgramadorSincronizacion
import edu.itvo.alertavecinal.domain.model.CategoriaIncidencia
import edu.itvo.alertavecinal.domain.model.ErrorDominio
import edu.itvo.alertavecinal.domain.model.EstadoIncidencia
import edu.itvo.alertavecinal.domain.model.EstadoSincronizacion
import edu.itvo.alertavecinal.domain.model.PuntoGeo
import edu.itvo.alertavecinal.domain.model.ReporteIncidencia
import edu.itvo.alertavecinal.domain.model.ResultadoDominio
import edu.itvo.alertavecinal.domain.model.SolicitudCrearReporte
import edu.itvo.alertavecinal.domain.reglas.ReglasDominio
import edu.itvo.alertavecinal.domain.repository.AutenticacionRepository
import edu.itvo.alertavecinal.domain.repository.IncidenciaRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import javax.inject.Inject

class IncidenciaRepositoryImpl @Inject constructor(
    private val dao: IncidenciaDao,
    private val remote: SupabaseIncidenciaDataSource,
    private val authRepository: AutenticacionRepository,
    private val programadorSincronizacion: ProgramadorSincronizacion
) : IncidenciaRepository {

    override fun observarIncidenciasCercanas(
        centro: PuntoGeo,
        radioKm: Int,
        categorias: Set<CategoriaIncidencia>
    ): Flow<List<ReporteIncidencia>> {
        if (categorias.isEmpty()) return flowOf(emptyList())

        return dao.observarPorCategorias(categorias.map { it.name })
            .map { entidades ->
                entidades
                    .map { it.toDomain() }
                    .filter { reporte ->
                        distanciaKm(centro, reporte.ubicacion) <= radioKm.toDouble()
                    }
            }
    }

    override suspend fun refrescarIncidenciasCercanas(
        centro: PuntoGeo,
        radioKm: Int
    ): ResultadoDominio<Unit> {
        return try {
            val remotas = remote.obtenerCercanas(
                latitud = centro.latitud,
                longitud = centro.longitud,
                radioMetros = radioKm * 1000.0
            ).map { it.toEntity() }

            val idsRemotos = remotas.map { it.id }.toSet()
            val idsObsoletosEnZona = dao.obtenerSincronizadas()
                .filter { entidad ->
                    entidad.id !in idsRemotos &&
                        distanciaKm(centro, PuntoGeo(entidad.latitud, entidad.longitud)) <= radioKm.toDouble()
                }
                .map { it.id }

            dao.reemplazarCacheZona(
                idsObsoletos = idsObsoletosEnZona,
                remotas = remotas
            )
            ResultadoDominio.Exito(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val error = if (e.esErrorDeRed()) ErrorDominio.SinConexion else ErrorDominio.ErrorDesconocido
            ResultadoDominio.Fallo(error)
        }
    }

    override suspend fun obtenerIncidenciaPorId(id: String): ReporteIncidencia? {
        return dao.obtenerPorId(id)?.toDomain()
    }

    override fun observarIncidenciaPorId(id: String): Flow<ReporteIncidencia?> {
        return dao.observarPorId(id).map { it?.toDomain() }
    }

    override fun observarCambiosRemotos(): Flow<Unit> = flow {
        try {
            remote.observarCambiosIncidencias().collect {
                emit(Unit)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Sin conexion o socket cerrado: la UI sigue operando con la cache local de Room
        }
    }

    override suspend fun crearReporte(
        solicitud: SolicitudCrearReporte
    ): ResultadoDominio<ReporteIncidencia> {
        val autorId = authRepository.obtenerUsuarioActualId()
            ?: return ResultadoDominio.Fallo(ErrorDominio.SinSesion)

        val ahora = System.currentTimeMillis()
        val entidadLocal = IncidenciaEntity(
            id = UUID.randomUUID().toString(),
            autorId = autorId,
            titulo = solicitud.titulo.trim(),
            descripcion = solicitud.descripcion.trim(),
            categoria = solicitud.categoria.name,
            estado = EstadoIncidencia.PENDIENTE.name,
            latitud = solicitud.ubicacion.latitud,
            longitud = solicitud.ubicacion.longitud,
            referenciaDireccion = solicitud.referenciaDireccion?.trim(),
            rutaFoto = solicitud.rutaFotoLocal,
            totalVotos = 0,
            usuarioVoto = false,
            estadoSincronizacion = EstadoSincronizacion.PENDIENTE_ENVIO.name,
            creadoEnMs = ahora,
            actualizadoEnMs = ahora
        )

        // 1. Guardado local inmediato (offline-first)
        dao.guardar(entidadLocal)

        // 2. Intento de envio inmediato a Supabase (foto -> fila)
        return try {
            val sincronizada = enviarReporteARemoto(entidadLocal)
            dao.guardar(sincronizada)
            ResultadoDominio.Exito(sincronizada.toDomain())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (e.esErrorDeRed()) {
                // Sin internet: queda en Room como PENDIENTE_ENVIO y se programa WorkManager
                programadorSincronizacion.programarSincronizacionPendientes()
                ResultadoDominio.Exito(entidadLocal.toDomain())
            } else {
                Log.e("IncidenciaRepository", "Error permanente al crear reporte", e)
                // Error permanente del servidor/RLS: no dejar un registro roto en pendientes
                dao.eliminarPorId(entidadLocal.id)
                ResultadoDominio.Fallo(ErrorDominio.ErrorDesconocido)
            }
        }
    }

    override suspend fun alternarVoto(incidenciaId: String): ResultadoDominio<Unit> {
        val usuarioId = authRepository.obtenerUsuarioActualId()
            ?: return ResultadoDominio.Fallo(ErrorDominio.SinSesion)

        return try {
            val ahoraVoto = remote.alternarVoto(incidenciaId, usuarioId)
            val local = dao.obtenerPorId(incidenciaId)
            if (local != null) {
                val delta = if (ahoraVoto) 1 else -1
                val nuevosVotos = (local.totalVotos + delta).coerceAtLeast(0)
                val nuevoEstado = if (
                    local.estado == EstadoIncidencia.PENDIENTE.name &&
                    nuevosVotos >= ReglasDominio.VOTOS_PARA_EN_REVISION
                ) {
                    EstadoIncidencia.EN_REVISION.name
                } else {
                    local.estado
                }
                dao.guardar(
                    local.copy(
                        totalVotos = nuevosVotos,
                        usuarioVoto = ahoraVoto,
                        estado = nuevoEstado,
                        actualizadoEnMs = System.currentTimeMillis()
                    )
                )
            }
            ResultadoDominio.Exito(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val error = if (e.esErrorDeRed()) ErrorDominio.SinConexion else ErrorDominio.ErrorDesconocido
            ResultadoDominio.Fallo(error)
        }
    }

    override suspend fun cambiarEstado(
        incidenciaId: String,
        nuevoEstado: EstadoIncidencia
    ): ResultadoDominio<Unit> {
        return try {
            remote.actualizarEstado(incidenciaId, nuevoEstado.name)
            val local = dao.obtenerPorId(incidenciaId)
            if (local != null) {
                dao.guardar(
                    local.copy(
                        estado = nuevoEstado.name,
                        actualizadoEnMs = System.currentTimeMillis()
                    )
                )
            }
            ResultadoDominio.Exito(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val error = if (e.esErrorDeRed()) ErrorDominio.SinConexion else ErrorDominio.ErrorDesconocido
            ResultadoDominio.Fallo(error)
        }
    }

    override suspend fun sincronizarPendientes(): ResultadoDominio<Int> {
        val autorId = authRepository.obtenerUsuarioActualId()
            ?: return ResultadoDominio.Fallo(ErrorDominio.SinSesion)

        val pendientes = dao.obtenerPendientesPorAutor(autorId)
        if (pendientes.isEmpty()) return ResultadoDominio.Exito(0)

        var sincronizados = 0
        var huboErrorDeRed = false

        for (pendiente in pendientes) {
            try {
                val sincronizada = enviarReporteARemoto(pendiente)
                dao.guardar(sincronizada)
                sincronizados++
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (e.esErrorDeRed()) {
                    huboErrorDeRed = true
                } else {
                    dao.guardar(
                        pendiente.copy(
                            estadoSincronizacion = EstadoSincronizacion.ERROR.name,
                            actualizadoEnMs = System.currentTimeMillis()
                        )
                    )
                }
            }
        }

        return if (huboErrorDeRed) {
            ResultadoDominio.Fallo(ErrorDominio.SinConexion)
        } else {
            ResultadoDominio.Exito(sincronizados)
        }
    }

    /**
     * Orden garantizado de envio:
     * 1) Si existe foto local, subirla primero a Supabase Storage (upsert idempotente).
     * 2) Insertar fila en PostgREST; si el UUID ya existia por reintento previo (23505),
     *    recuperar la fila existente y considerarla sincronizada.
     */
    private suspend fun enviarReporteARemoto(entidad: IncidenciaEntity): IncidenciaEntity {
        val rutaFotoRemota = resolverUrlFoto(entidad)
        val entidadLista = entidad.copy(rutaFoto = rutaFotoRemota)

        val remota = try {
            remote.crearIncidencia(entidadLista.toCrearDto())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (e.esConflictoDuplicado()) {
                remote.obtenerPorId(entidadLista.id)
                    ?: return entidadLista.copy(
                        estadoSincronizacion = EstadoSincronizacion.SINCRONIZADO.name
                    )
            } else {
                throw e
            }
        }

        return remota.toEntity()
    }

    private suspend fun resolverUrlFoto(entidad: IncidenciaEntity): String? {
        val ruta = entidad.rutaFoto?.takeIf { it.isNotBlank() } ?: return null
        if (ruta.startsWith("http://") || ruta.startsWith("https://")) {
            return ruta
        }

        val archivo = File(ruta)
        if (!archivo.exists() || !archivo.isFile) return null

        val bytes = withContext(Dispatchers.IO) { archivo.readBytes() }
        val extension = archivo.extension
            .lowercase()
            .takeIf { it in setOf("webp", "jpg", "jpeg") }
            ?: EsquemaSupabase.Storage.EXTENSION_WEBP

        return remote.subirFoto(
            usuarioId = entidad.autorId,
            incidenciaId = entidad.id,
            bytes = bytes,
            extension = extension
        )
    }

    private fun distanciaKm(a: PuntoGeo, b: PuntoGeo): Double {
        val radioTierraKm = 6371.0
        val dLat = Math.toRadians(b.latitud - a.latitud)
        val dLon = Math.toRadians(b.longitud - a.longitud)
        val sinLat = sin(dLat / 2).pow(2)
        val sinLon = sin(dLon / 2).pow(2)
        val h = sinLat + cos(Math.toRadians(a.latitud)) * cos(Math.toRadians(b.latitud)) * sinLon
        return 2 * radioTierraKm * atan2(sqrt(h), sqrt(1 - h))
    }
}