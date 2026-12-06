package edu.itvo.alertavecinal.data.local.dao

import androidx.room.Dao
import androidx.room.Query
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

    @Query("SELECT * FROM incidencias WHERE estadoSincronizacion != 'SINCRONIZADO'")
    suspend fun obtenerPendientes(): List<IncidenciaEntity>

    @Upsert
    suspend fun guardar(incidencia: IncidenciaEntity)

    @Upsert
    suspend fun guardarLista(incidencias: List<IncidenciaEntity>)

    @Query("DELETE FROM incidencias WHERE id = :id")
    suspend fun eliminarPorId(id: String)
}