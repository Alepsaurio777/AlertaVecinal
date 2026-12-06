package edu.itvo.alertavecinal.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
// Data Transfer Object
@Serializable
data class IncidenciaRemotaDto(
    val id: String,
    @SerialName("autor_id")
    val autorId: String,
    val titulo: String,
    val descripcion: String,
    val categoria: String,
    val estado: String,
    val latitud: Double,
    val longitud: Double,
    @SerialName("referencia_direccion")
    val referenciaDireccion: String? = null,
    @SerialName("ruta_foto")
    val rutaFoto: String? = null,
    @SerialName("total_votos")
    val totalVotos: Int = 0,
    @SerialName("usuario_voto")
    val usuarioVoto: Boolean = false,
    @SerialName("creado_en")
    val creadoEn: String,
    @SerialName("actualizado_en")
    val actualizadoEn: String
)

@Serializable
data class CrearIncidenciaRemotaDto(
    val id: String,
    @SerialName("autor_id")
    val autorId: String,
    val titulo: String,
    val descripcion: String,
    val categoria: String,
    val latitud: Double,
    val longitud: Double,
    @SerialName("referencia_direccion")
    val referenciaDireccion: String? = null,
    @SerialName("ruta_foto")
    val rutaFoto: String? = null
)

@Serializable
data class ParametrosCercanasDto(
    @SerialName("p_latitud")
    val latitud: Double,
    @SerialName("p_longitud")
    val longitud: Double,
    @SerialName("p_radio_metros")
    val radioMetros: Double,
    @SerialName("p_categoria")
    val categoria: String? = null,
    @SerialName("p_estado")
    val estado: String? = null,
    @SerialName("p_limite")
    val limite: Int = 100
)

@Serializable
data class VotoIncidenciaDto(
    @SerialName("incidencia_id")
    val incidenciaId: String,
    @SerialName("usuario_id")
    val usuarioId: String
)