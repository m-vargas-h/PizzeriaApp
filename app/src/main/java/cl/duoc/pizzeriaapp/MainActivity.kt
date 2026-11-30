package cl.duoc.pizzeriaapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import cl.duoc.pizzeriaapp.ui.screens.PizzeriaRoute
import cl.duoc.pizzeriaapp.ui.theme.PizzeriaAppTheme
import cl.duoc.pizzeriaapp.ui.viewmodel.PizzeriaViewModel

// Punto de entrada de la aplicación: crea el ViewModel y delega toda la interfaz al módulo :ui
class MainActivity : ComponentActivity() {

    // by viewModels(): el sistema crea el ViewModel una vez y lo conserva al rotar la pantalla
    private val viewModel: PizzeriaViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            PizzeriaAppTheme {
                PizzeriaRoute(viewModel)
            }
        }
    }
}
