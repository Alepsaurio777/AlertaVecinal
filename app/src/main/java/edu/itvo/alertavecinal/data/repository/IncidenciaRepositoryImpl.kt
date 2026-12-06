package edu.itvo.alertavecinal.data.repository

import edu.itvo.alertavecinal.data.local.dao.IncidenciaDao
import edu.itvo.alertavecinal.data.local.entity.IncidenciaEntity
import edu.itvo.alertavecinal.data.mapper.toCrearDto
import edu.itvo.alertavecinal.data.mapper.toDomain
import edu.itvo.alertavecinal.data.mapper.toEntity
import edu.itvo.alertavecinal.data.remote.SupabaseIncidenciaDataSource
import edu.itvo.alertavecinal.domain.model.CategoriaIncidencia
import edu.itvo.alertavecinal.domain.model.ErrorDominio
import edu.itvo.alertavecinal.domain.model.EstadoIncidencia
import edu.itvo.alertavecinal.domain.model.EstadoSincronizacion
import edu.itvo.alertavecinal.domain.model.PuntoGeo
import edu.itvo.alertavecinal.domain.model.ReporteIncidencia
import edu.itvo.alertavecinal.domain.model.ResultadoDominio
import edu.itvo.alertavecinal.domain.model.SolicitudCrearReporte
import edu.itvo.alertavecinal.domain.repository.AutenticacionRepository
import edu.itvo.alertavecinal.domain.repository.IncidenciaRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.util.UUID
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

class IncidenciaRepositoryImpl(
    private val dao: IncidenciaDao,
    private val remote: SupabaseIncidenciaDataSource,
    private val authRepository: AutenticacionRepository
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
            )
            dao.guardarLista(remotas.map { it.toEntity() })
            ResultadoDominio.Exito(Unit)
        } catch (e: IOException) {
            ResultadoDominio.Fallo(ErrorDominio.SinConexion)
        } catch (e: Exception) {
            ResultadoDominio.Fallo(ErrorDominio.ErrorDesconocido)
        }
    }

    override suspend fun obtenerIncidenciaPorId(id: String): ReporteIncidencia? {
        return dao.obtenerPorId(id)?.toDomain()
    }

    override fun observarIncidenciaPorId(id: String): Flow<ReporteIncidencia?> {
        return dao.observarPorId(id).map { it?.toDomain() }
    }

    override suspend fun crearReporte(
        solicitud: SolicitudCrearReporte
    ): ResultadoDominio<ReporteIncidencia> {
        val autorId = authRepository.obtenerUsuarioActualId()
            ?: return ResultadoDominio.Fallo(ErrorDominio.SinSesion)

        val ahora = System.currentTimeMillis()
        val estadoPendiente = EstadoSincronizacion.entries
            .firstOrNull { it != EstadoSincronizacion.SINCRONIZADO }
            ?: EstadoSincronizacion.SINCRONIZADO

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
            estadoSincronizacion = estadoPendiente.name,
            creadoEnMs = ahora,
            actualizadoEnMs = ahora
        )

        // 1. Guardado local inmediato (offline-first)
        dao.guardar(entidadLocal)

        // 2. Intento de envío inmediato a Supabase
        return try {
            val remota = remote.crearIncidencia(entidadLocal.toCrearDto())
            val sincronizada = remota.toEntity()
            dao.guardar(sincronizada)
            ResultadoDominio.Exito(sincronizada.toDomain())
        } catch (e: IOException) {
            // Sin internet: queda guardada en Room como pendiente para WorkManager
            ResultadoDominio.Exito(entidadLocal.toDomain())
        } catch (e: Exception) {
            ResultadoDominio.Exito(entidadLocal.toDomain())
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
                    local.estado == EstadoIncidencia.PENDIENTE.name && nuevosVotos >= 2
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
        } catch (e: IOException) {
            ResultadoDominio.Fallo(ErrorDominio.SinConexion)
        } catch (e: Exception) {
            ResultadoDominio.Fallo(ErrorDominio.ErrorDesconocido)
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
        } catch (e: IOException) {
            ResultadoDominio.Fallo(ErrorDominio.SinConexion)
        } catch (e: Exception) {
            ResultadoDominio.Fallo(ErrorDominio.ErrorDesconocido)
        }
    }

    override suspend fun sincronizarPendientes(): ResultadoDominio<Int> {
        val pendientes = dao.obtenerPendientes()
        if (pendientes.isEmpty()) return ResultadoDominio.Exito(0)

        var sincronizados = 0
        for (pendiente in pendientes) {
            try {
                val remota = remote.crearIncidencia(pendiente.toCrearDto())
                dao.guardar(remota.toEntity())
                sincronizados++
            } catch (_: Exception) {
                // Se mantiene pendiente para el siguiente intento
            }
        }
        return ResultadoDominio.Exito(sincronizados)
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