package edu.itvo.alertavecinal

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import dagger.hilt.android.HiltAndroidApp
import org.osmdroid.config.Configuration as OsmConfiguration
import java.io.File
import javax.inject.Inject

/**
 * Punto de entrada global de la aplicacion.
 * Inicializa el contenedor Hilt, configura HiltWorkerFactory para WorkManager y prepara la cache privada de OSMDroid.
 */
@HiltAndroidApp
class AlertaVecinalApp : Application(), Configuration.Provider {

    @Inject
    lateinit var fabricaWorkers: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(fabricaWorkers)
            .build()

    override fun onCreate() {
        super.onCreate()
        configurarMapaOpenStreetMap()
    }

    private fun configurarMapaOpenStreetMap() {
        val carpetaCacheMapa = File(cacheDir, "osmdroid_tiles").apply { mkdirs() }
        OsmConfiguration.getInstance().apply {
            userAgentValue = BuildConfig.OSM_USER_AGENT
            osmdroidBasePath = cacheDir
            osmdroidTileCache = carpetaCacheMapa
        }
    }
}
