package edu.itvo.alertavecinal.di

import android.content.Context
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import edu.itvo.alertavecinal.data.sensor.RastreadorUbicacionImpl
import edu.itvo.alertavecinal.domain.sensor.RastreadorUbicacion
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class LocationModule {

    @Binds
    @Singleton
    abstract fun vincularRastreadorUbicacion(
        impl: RastreadorUbicacionImpl
    ): RastreadorUbicacion

    companion object {
        @Provides
        @Singleton
        fun proveerFusedLocationClient(
            @ApplicationContext context: Context
        ): FusedLocationProviderClient =
            LocationServices.getFusedLocationProviderClient(context)
    }
}
