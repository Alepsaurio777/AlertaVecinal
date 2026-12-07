package edu.itvo.alertavecinal

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import edu.itvo.alertavecinal.presentation.main.MainViewModel
import edu.itvo.alertavecinal.presentation.navigation.AlertaNavHost
import edu.itvo.alertavecinal.presentation.theme.AlertaVecinalTheme

/**
 * Actividad raiz habilitada para inyeccion con Hilt.
 * Observa el tema persistido en DataStore y aloja el grafo de navegacion de Jetpack Compose.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MainViewModel = hiltViewModel()
            val modoTema by viewModel.modoTema.collectAsStateWithLifecycle()
            val correoUsuario by viewModel.correoUsuario.collectAsStateWithLifecycle()

            AlertaVecinalTheme(modoTema = modoTema) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AlertaNavHost(
                        modoTemaActual = modoTema,
                        correoUsuario = correoUsuario,
                        onCambiarTema = viewModel::cambiarModoTema
                    )
                }
            }
        }
    }
}
