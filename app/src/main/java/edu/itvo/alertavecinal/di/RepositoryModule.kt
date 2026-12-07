package edu.itvo.alertavecinal.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import edu.itvo.alertavecinal.data.local.dao.IncidenciaDao
import edu.itvo.alertavecinal.data.local.datastore.PreferenciasRepositoryImpl
import edu.itvo.alertavecinal.data.remote.SupabaseIncidenciaDataSource
import edu.itvo.alertavecinal.data.repository.AutenticacionRepositoryImpl
import edu.itvo.alertavecinal.data.repository.IncidenciaRepositoryImpl
import edu.itvo.alertavecinal.data.sync.ProgramadorSincronizacion
import edu.itvo.alertavecinal.domain.repository.AutenticacionRepository
import edu.itvo.alertavecinal.domain.repository.IncidenciaRepository
import edu.itvo.alertavecinal.domain.repository.PreferenciasRepository
import io.github.jan.supabase.SupabaseClient
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {

    @Provides
    @Singleton
    fun proveerPreferenciasRepository(
        dataStore: DataStore<Preferences>
    ): PreferenciasRepository {
        return PreferenciasRepositoryImpl(dataStore)
    }

    @Provides
    @Singleton
    fun proveerAutenticacionRepository(
        supabase: SupabaseClient,
        dao: IncidenciaDao
    ): AutenticacionRepository {
        return AutenticacionRepositoryImpl(
            supabase = supabase,
            incidenciaDao = dao
        )
    }

    @Provides
    @Singleton
    fun proveerIncidenciaRepository(
        dao: IncidenciaDao,
        remote: SupabaseIncidenciaDataSource,
        authRepository: AutenticacionRepository,
        programadorSincronizacion: ProgramadorSincronizacion
    ): IncidenciaRepository {
        return IncidenciaRepositoryImpl(
            dao = dao,
            remote = remote,
            authRepository = authRepository,
            programadorSincronizacion = programadorSincronizacion
        )
    }
}