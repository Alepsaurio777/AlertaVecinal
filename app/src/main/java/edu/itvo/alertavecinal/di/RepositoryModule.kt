package edu.itvo.alertavecinal.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import edu.itvo.alertavecinal.data.local.datastore.PreferenciasRepositoryImpl
import edu.itvo.alertavecinal.data.repository.AutenticacionRepositoryImpl
import edu.itvo.alertavecinal.data.repository.IncidenciaRepositoryImpl
import edu.itvo.alertavecinal.domain.repository.AutenticacionRepository
import edu.itvo.alertavecinal.domain.repository.IncidenciaRepository
import edu.itvo.alertavecinal.domain.repository.PreferenciasRepository
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun vincularPreferenciasRepository(
        impl: PreferenciasRepositoryImpl
    ): PreferenciasRepository

    @Binds
    @Singleton
    abstract fun vincularAutenticacionRepository(
        impl: AutenticacionRepositoryImpl
    ): AutenticacionRepository

    @Binds
    @Singleton
    abstract fun vincularIncidenciaRepository(
        impl: IncidenciaRepositoryImpl
    ): IncidenciaRepository
}
