package edu.itvo.alertavecinal.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
// Tabla en room
@Entity(tableName = "incidencias")
data class IncidenciaEntity(
    @PrimaryKey
    val id: String,
    val autorId: String,
    val titulo: String,
    val descripcion: String,
    val categoria: String,
    val estado: String,
    val latitud: Double,
    val longitud: Double,
    val referenciaDireccion: String?,
    val rutaFoto: String?,
    val totalVotos: Int,
    val usuarioVoto: Boolean,
    val estadoSincronizacion: String,
    val creadoEnMs: Long,
    val actualizadoEnMs: Long
)