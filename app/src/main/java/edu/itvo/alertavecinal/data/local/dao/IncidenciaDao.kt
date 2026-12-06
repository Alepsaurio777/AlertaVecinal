package edu.itvo.alertavecinal.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import edu.itvo.alertavecinal.data.local.entity.IncidenciaEntity
import kotlinx.coroutines.flow.Flow

// DATA ACCESS OBJECTS. Consultas y acciones sobre la tabla Incidencias

@Dao
interface IncidenciaDao {

    @Query(
        """
        SELECT * FROM incidencias
        WHERE categoria IN (:categorias)
        ORDER BY creadoEnMs DESC
        """
    )
    fun observarPorCategorias(categorias: List<String>): Flow<List<IncidenciaEntity>>

    @Query("SELECT * FROM incidencias WHERE id = :id LIMIT 1")
    fun observarPorId(id: String): Flow<IncidenciaEntity?>

    @Query("SELECT * FROM incidencias WHERE id = :id LIMIT 1")
    suspend fun obtenerPorId(id: String): IncidenciaEntity?

    @Query(
        """
        SELECT * FROM incidencias
        WHERE autorId = :autorId
          AND estadoSincronizacion IN ('PENDIENTE_ENVIO', 'SINCRONIZANDO')
        ORDER BY creadoEnMs ASC
        """
    )
    suspend fun obtenerPendientesPorAutor(autorId: String): List<IncidenciaEntity>

    @Query("SELECT * FROM incidencias WHERE estadoSincronizacion = 'SINCRONIZADO'")
    suspend fun obtenerSincronizadas(): List<IncidenciaEntity>

    @Query("SELECT id FROM incidencias WHERE estadoSincronizacion != 'SINCRONIZADO'")
    suspend fun obtenerIdsPendientes(): List<String>

    @Upsert
    suspend fun guardar(incidencia: IncidenciaEntity)

    @Upsert
    suspend fun guardarLista(incidencias: List<IncidenciaEntity>)

    @Query("DELETE FROM incidencias WHERE id = :id")
    suspend fun eliminarPorId(id: String)

    @Query("DELETE FROM incidencias WHERE id IN (:ids)")
    suspend fun eliminarPorIds(ids: List<String>)

    @Query("UPDATE incidencias SET usuarioVoto = 0")
    suspend fun limpiarVotosUsuario()

    @Transaction
    suspend fun reemplazarCacheZona(
        idsObsoletos: List<String>,
        remotas: List<IncidenciaEntity>
    ) {
        if (idsObsoletos.isNotEmpty()) {
            eliminarPorIds(idsObsoletos)
        }
        val idsPendientes = obtenerIdsPendientes().toSet()
        val remotasSinConflicto = remotas.filterNot { it.id in idsPendientes }
        if (remotasSinConflicto.isNotEmpty()) {
            guardarLista(remotasSinConflicto)
        }
    }
}