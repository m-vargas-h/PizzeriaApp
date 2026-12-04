package cl.duoc.pizzeriaapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.duoc.pizzeriaapp.ui.screens.PizzeriaRoute
import cl.duoc.pizzeriaapp.ui.theme.PizzeriaAppTheme
import cl.duoc.pizzeriaapp.ui.viewmodel.PizzeriaViewModel

// Punto de entrada de la aplicación: obtiene los repositorios del contenedor y delega la interfaz al módulo :ui
class MainActivity : ComponentActivity() {

    // by viewModels + factory: el ViewModel recibe sus repositorios (interfaces) desde AppContainer
    private val viewModel: PizzeriaViewModel by viewModels {
        val container = (application as PizzeriaApplication).container
        viewModelFactory {
            initializer {
                PizzeriaViewModel(
                    container.resumenRepository,
                    container.clienteRepository,
                    container.pedidoRepository
                )
            }
        }
    }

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
