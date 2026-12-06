package edu.itvo.alertavecinal.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import edu.itvo.alertavecinal.data.local.dao.IncidenciaDao
import edu.itvo.alertavecinal.data.local.entity.IncidenciaEntity
// Aca es donde se une la bd
@Database(
    entities = [IncidenciaEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AlertaVecinalDatabase : RoomDatabase() {
    abstract fun incidenciaDao(): IncidenciaDao
}