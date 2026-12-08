package edu.itvo.alertavecinal.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import edu.itvo.alertavecinal.data.multimedia.CompresorImagenWebp
import edu.itvo.alertavecinal.domain.multimedia.ProcesadorFoto
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class MediaModule {

    @Binds
    @Singleton
    abstract fun vincularProcesadorFoto(
        impl: CompresorImagenWebp
    ): ProcesadorFoto
}
