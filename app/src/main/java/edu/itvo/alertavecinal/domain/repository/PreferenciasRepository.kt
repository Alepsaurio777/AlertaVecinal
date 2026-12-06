package edu.itvo.alertavecinal.domain.repository

import edu.itvo.alertavecinal.domain.model.CategoriaIncidencia
import edu.itvo.alertavecinal.domain.model.ModoTema
import edu.itvo.alertavecinal.domain.model.PreferenciasUsuario
import kotlinx.coroutines.flow.Flow

interface PreferenciasRepository {
    fun observarPreferencias(): Flow<PreferenciasUsuario>
    suspend fun actualizarRadioBusqueda(radioKm: Int)
    suspend fun actualizarCategoriasVisibles(categorias: Set<CategoriaIncidencia>)
    suspend fun actualizarModoTema(modoTema: ModoTema)
}