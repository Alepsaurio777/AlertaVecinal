package edu.itvo.alertavecinal.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import edu.itvo.alertavecinal.data.contrato.ConstantesLocales
import edu.itvo.alertavecinal.data.local.AlertaVecinalDatabase
import edu.itvo.alertavecinal.data.local.dao.IncidenciaDao
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = ConstantesLocales.Preferencias.ARCHIVO_DATASTORE
)

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun proveerBaseDatos(
        @ApplicationContext context: Context
    ): AlertaVecinalDatabase {
        return Room.databaseBuilder(
            context,
            AlertaVecinalDatabase::class.java,
            ConstantesLocales.BaseDatos.NOMBRE
        )
            .fallbackToDestructiveMigration()
            .build()
    }

    @Provides
    @Singleton
    fun proveerIncidenciaDao(
        database: AlertaVecinalDatabase
    ): IncidenciaDao {
        return database.incidenciaDao()
    }

    @Provides
    @Singleton
    fun proveerDataStore(
        @ApplicationContext context: Context
    ): DataStore<Preferences> {
        return context.dataStore
    }
}