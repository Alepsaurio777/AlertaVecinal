package edu.itvo.alertavecinal.data.local.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import edu.itvo.alertavecinal.data.contrato.ConstantesLocales
import edu.itvo.alertavecinal.domain.model.CategoriaIncidencia
import edu.itvo.alertavecinal.domain.model.ModoTema
import edu.itvo.alertavecinal.domain.model.PreferenciasUsuario
import edu.itvo.alertavecinal.domain.reglas.ReglasDominio
import edu.itvo.alertavecinal.domain.repository.PreferenciasRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

// Ajustes que no necesitan la bd, pero si tienen claves par-valor
class PreferenciasRepositoryImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>
) : PreferenciasRepository {

    private object Claves {
        val RADIO_BUSQUEDA = intPreferencesKey(ConstantesLocales.Preferencias.CLAVE_RADIO_KM)
        val CATEGORIAS_VISIBLES = stringSetPreferencesKey(ConstantesLocales.Preferencias.CLAVE_CATEGORIAS_VISIBLES)
        val MODO_TEMA = stringPreferencesKey(ConstantesLocales.Preferencias.CLAVE_MODO_TEMA)
    }

    override fun observarPreferencias(): Flow<PreferenciasUsuario> {
        return dataStore.data.map { prefs ->
            val radio = prefs[Claves.RADIO_BUSQUEDA] ?: ReglasDominio.RADIO_POR_DEFECTO_KM

            val categoriasGuardadas = prefs[Claves.CATEGORIAS_VISIBLES]
            val categorias = if (categoriasGuardadas == null) {
                CategoriaIncidencia.entries.toSet()
            } else {
                categoriasGuardadas.mapNotNull { nombre ->
                    runCatching { CategoriaIncidencia.valueOf(nombre) }.getOrNull()
                }.toSet()
            }

            val temaGuardado = prefs[Claves.MODO_TEMA]
            val modoTema = temaGuardado?.let { nombre ->
                runCatching { ModoTema.valueOf(nombre) }.getOrNull()
            } ?: ModoTema.SISTEMA

            PreferenciasUsuario(
                radioBusqueda = radio,
                categoriasVisibles = categorias,
                modoTema = modoTema
            )
        }
    }

    override suspend fun actualizarRadioBusqueda(radioKm: Int) {
        dataStore.edit { prefs ->
            prefs[Claves.RADIO_BUSQUEDA] = radioKm
        }
    }

    override suspend fun actualizarCategoriasVisibles(categorias: Set<CategoriaIncidencia>) {
        dataStore.edit { prefs ->
            prefs[Claves.CATEGORIAS_VISIBLES] = categorias.map { it.name }.toSet()
        }
    }

    override suspend fun actualizarModoTema(modoTema: ModoTema) {
        dataStore.edit { prefs ->
            prefs[Claves.MODO_TEMA] = modoTema.name
        }
    }
}