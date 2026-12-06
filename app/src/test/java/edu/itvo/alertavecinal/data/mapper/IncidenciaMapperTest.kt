package edu.itvo.alertavecinal.data.mapper

import edu.itvo.alertavecinal.data.local.entity.IncidenciaEntity
import edu.itvo.alertavecinal.data.remote.dto.IncidenciaRemotaDto
import edu.itvo.alertavecinal.domain.model.CategoriaIncidencia
import edu.itvo.alertavecinal.domain.model.EstadoIncidencia
import edu.itvo.alertavecinal.domain.model.EstadoSincronizacion
import edu.itvo.alertavecinal.domain.model.PuntoGeo
import edu.itvo.alertavecinal.domain.model.ReporteIncidencia
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class IncidenciaMapperTest {

    @Test
    fun `dto remoto se mapea a entidad sincronizada con fechas ISO en milisegundos`() {
        val creadoIso = "2026-12-05T18:30:00Z"
        val actualizadoIso = "2026-12-05T19:00:00Z"
        val dto = IncidenciaRemotaDto(
            id = "rep-100",
            autorId = "usr-1",
            titulo = "Bache en calzada",
            descripcion = "Bache profundo frente al parque central.",
            categoria = "BACHE_VIALIDAD",
            estado = "EN_REVISION",
            latitud = 17.0608,
            longitud = -96.7253,
            referenciaDireccion = "Frente al zocalo",
            rutaFoto = "https://ejemplo.supabase.co/storage/v1/object/public/fotos-incidencias/usr-1/rep-100.webp",
            totalVotos = 2,
            usuarioVoto = true,
            creadoEn = creadoIso,
            actualizadoEn = actualizadoIso
        )

        val entidad = dto.toEntity()

        assertEquals("rep-100", entidad.id)
        assertEquals(EstadoSincronizacion.SINCRONIZADO.name, entidad.estadoSincronizacion)
        assertEquals(Instant.parse(creadoIso).toEpochMilli(), entidad.creadoEnMs)
        assertEquals(Instant.parse(actualizadoIso).toEpochMilli(), entidad.actualizadoEnMs)
        assertEquals(2, entidad.totalVotos)
        assertEquals(true, entidad.usuarioVoto)
    }

    @Test
    fun `entidad y modelo de dominio conservan todos los campos en ida y vuelta`() {
        val original = ReporteIncidencia(
            id = "rep-200",
            autorId = "usr-2",
            titulo = "Luminaria apagada",
            descripcion = "No enciende desde hace tres dias en la esquina norte.",
            categoria = CategoriaIncidencia.ALUMBRADO,
            estado = EstadoIncidencia.PENDIENTE,
            ubicacion = PuntoGeo(latitud = 17.0732, longitud = -96.7266),
            referenciaDireccion = "Esquina Reforma",
            rutaFoto = "/local/evidencia.webp",
            totalVotos = 1,
            usuarioVoto = false,
            estadoSincronizacion = EstadoSincronizacion.PENDIENTE_ENVIO,
            creadoEnMs = 1_700_000_000_000L,
            actualizadoEnMs = 1_700_000_005_000L
        )

        val reconstruido = original.toEntity().toDomain()

        assertEquals(original, reconstruido)
    }

    @Test
    fun `entidad con valores desconocidos de enum aplica respaldos seguros`() {
        val entidad = IncidenciaEntity(
            id = "rep-300",
            autorId = "usr-3",
            titulo = "Reporte antiguo",
            descripcion = "Descripcion valida de prueba para respaldo.",
            categoria = "CATEGORIA_DESCONOCIDA",
            estado = "ESTADO_DESCONOCIDO",
            latitud = 17.0,
            longitud = -96.7,
            referenciaDireccion = null,
            rutaFoto = null,
            totalVotos = 0,
            usuarioVoto = false,
            estadoSincronizacion = "SYNC_DESCONOCIDO",
            creadoEnMs = 1_000L,
            actualizadoEnMs = 2_000L
        )

        val dominio = entidad.toDomain()

        assertEquals(CategoriaIncidencia.entries.first(), dominio.categoria)
        assertEquals(EstadoIncidencia.PENDIENTE, dominio.estado)
        assertEquals(EstadoSincronizacion.SINCRONIZADO, dominio.estadoSincronizacion)
    }
}
