package edu.itvo.alertavecinal.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import edu.itvo.alertavecinal.domain.repository.AutenticacionRepository
import edu.itvo.alertavecinal.domain.repository.IncidenciaRepository
import edu.itvo.alertavecinal.domain.usecase.AlternarVotoUseCase
import edu.itvo.alertavecinal.domain.usecase.CambiarEstadoIncidenciaUseCase
import edu.itvo.alertavecinal.domain.usecase.CrearReporteUseCase
import edu.itvo.alertavecinal.domain.usecase.ObservarIncidenciasCercanasUseCase
import edu.itvo.alertavecinal.domain.usecase.RefrescarIncidenciasUseCase
import edu.itvo.alertavecinal.domain.usecase.SincronizarPendientesUseCase
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object UseCaseModule {

    @Provides
    @Singleton
    fun proveerObservarIncidenciasCercanasUseCase(
        incidenciaRepository: IncidenciaRepository
    ): ObservarIncidenciasCercanasUseCase =
        ObservarIncidenciasCercanasUseCase(incidenciaRepository)

    @Provides
    @Singleton
    fun proveerRefrescarIncidenciasUseCase(
        incidenciaRepository: IncidenciaRepository
    ): RefrescarIncidenciasUseCase =
        RefrescarIncidenciasUseCase(incidenciaRepository)

    @Provides
    @Singleton
    fun proveerCrearReporteUseCase(
        incidenciaRepository: IncidenciaRepository,
        autenticacionRepository: AutenticacionRepository
    ): CrearReporteUseCase =
        CrearReporteUseCase(incidenciaRepository, autenticacionRepository)

    @Provides
    @Singleton
    fun proveerAlternarVotoUseCase(
        incidenciaRepository: IncidenciaRepository,
        autenticacionRepository: AutenticacionRepository
    ): AlternarVotoUseCase =
        AlternarVotoUseCase(incidenciaRepository, autenticacionRepository)

    @Provides
    @Singleton
    fun proveerCambiarEstadoIncidenciaUseCase(
        incidenciaRepository: IncidenciaRepository,
        autenticacionRepository: AutenticacionRepository
    ): CambiarEstadoIncidenciaUseCase =
        CambiarEstadoIncidenciaUseCase(incidenciaRepository, autenticacionRepository)

    @Provides
    @Singleton
    fun proveerSincronizarPendientesUseCase(
        incidenciaRepository: IncidenciaRepository,
        autenticacionRepository: AutenticacionRepository
    ): SincronizarPendientesUseCase =
        SincronizarPendientesUseCase(incidenciaRepository, autenticacionRepository)
}
