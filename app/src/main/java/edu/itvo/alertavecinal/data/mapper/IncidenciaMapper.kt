package edu.itvo.alertavecinal.data.mapper

import edu.itvo.alertavecinal.data.local.entity.IncidenciaEntity
import edu.itvo.alertavecinal.data.remote.dto.CrearIncidenciaRemotaDto
import edu.itvo.alertavecinal.data.remote.dto.IncidenciaRemotaDto
import edu.itvo.alertavecinal.domain.model.CategoriaIncidencia
import edu.itvo.alertavecinal.domain.model.EstadoIncidencia
import edu.itvo.alertavecinal.domain.model.EstadoSincronizacion
import edu.itvo.alertavecinal.domain.model.PuntoGeo
import edu.itvo.alertavecinal.domain.model.ReporteIncidencia
import java.time.Instant

fun IncidenciaEntity.toDomain(): ReporteIncidencia {
    return ReporteIncidencia(
        id = id,
        autorId = autorId,
        titulo = titulo,
        descripcion = descripcion,
        categoria = runCatching { CategoriaIncidencia.valueOf(categoria) }
            .getOrDefault(CategoriaIncidencia.entries.first()),
        estado = runCatching { EstadoIncidencia.valueOf(estado) }
            .getOrDefault(EstadoIncidencia.PENDIENTE),
        ubicacion = PuntoGeo(latitud = latitud, longitud = longitud),
        referenciaDireccion = referenciaDireccion,
        rutaFoto = rutaFoto,
        totalVotos = totalVotos,
        usuarioVoto = usuarioVoto,
        estadoSincronizacion = runCatching { EstadoSincronizacion.valueOf(estadoSincronizacion) }
            .getOrDefault(EstadoSincronizacion.SINCRONIZADO),
        creadoEnMs = creadoEnMs,
        actualizadoEnMs = actualizadoEnMs
    )
}

fun ReporteIncidencia.toEntity(): IncidenciaEntity {
    return IncidenciaEntity(
        id = id,
        autorId = autorId,
        titulo = titulo,
        descripcion = descripcion,
        categoria = categoria.name,
        estado = estado.name,
        latitud = ubicacion.latitud,
        longitud = ubicacion.longitud,
        referenciaDireccion = referenciaDireccion,
        rutaFoto = rutaFoto,
        totalVotos = totalVotos,
        usuarioVoto = usuarioVoto,
        estadoSincronizacion = estadoSincronizacion.name,
        creadoEnMs = creadoEnMs,
        actualizadoEnMs = actualizadoEnMs
    )
}

fun IncidenciaRemotaDto.toEntity(): IncidenciaEntity {
    return IncidenciaEntity(
        id = id,
        autorId = autorId,
        titulo = titulo,
        descripcion = descripcion,
        categoria = categoria,
        estado = estado,
        latitud = latitud,
        longitud = longitud,
        referenciaDireccion = referenciaDireccion,
        rutaFoto = rutaFoto,
        totalVotos = totalVotos,
        usuarioVoto = usuarioVoto,
        estadoSincronizacion = EstadoSincronizacion.SINCRONIZADO.name,
        creadoEnMs = parsearIsoAMs(creadoEn),
        actualizadoEnMs = parsearIsoAMs(actualizadoEn)
    )
}

fun IncidenciaEntity.toCrearDto(): CrearIncidenciaRemotaDto {
    return CrearIncidenciaRemotaDto(
        id = id,
        autorId = autorId,
        titulo = titulo,
        descripcion = descripcion,
        categoria = categoria,
        latitud = latitud,
        longitud = longitud,
        referenciaDireccion = referenciaDireccion,
        rutaFoto = rutaFoto
    )
}

private fun parsearIsoAMs(fechaIso: String): Long {
    return runCatching { Instant.parse(fechaIso).toEpochMilli() }
        .getOrElse { System.currentTimeMillis() }
}