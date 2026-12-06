package edu.itvo.alertavecinal.domain.model

data class PreferenciasUsuario (
    val radioBusqueda: Int,
    val categoriasVisibles: Set<CategoriaIncidencia>,
    val modoTema: ModoTema
)