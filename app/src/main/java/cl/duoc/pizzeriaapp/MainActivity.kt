package cl.duoc.pizzeriaapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import cl.duoc.pizzeriaapp.ui.screens.PizzeriaRoute
import cl.duoc.pizzeriaapp.ui.theme.PizzeriaAppTheme
import cl.duoc.pizzeriaapp.ui.viewmodel.ConsultaViewModel
import cl.duoc.pizzeriaapp.ui.viewmodel.MainViewModel
import cl.duoc.pizzeriaapp.ui.viewmodel.PizzeriaViewModelFactory
import cl.duoc.pizzeriaapp.ui.viewmodel.RegistroViewModel

// Punto de entrada de la aplicación: crea los ViewModels con sus repositorios y delega la interfaz al módulo :ui
class MainActivity : ComponentActivity() {

    // Factory con los repositorios de AppContainer (una sola instancia compartida por toda la app)
    private val factory by lazy {
        val container = (application as PizzeriaApplication).container
        PizzeriaViewModelFactory.crear(
            container.resumenRepository,
            container.clienteRepository,
            container.productoRepository,
            container.pedidoRepository
        )
    }

    // by viewModels(): el sistema crea cada ViewModel una vez y lo conserva al rotar la pantalla
    private val mainViewModel: MainViewModel by viewModels { factory }
    private val registroViewModel: RegistroViewModel by viewModels { factory }
    private val consultaViewModel: ConsultaViewModel by viewModels { factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            PizzeriaAppTheme {
                PizzeriaRoute(
                    mainViewModel = mainViewModel,
                    registroViewModel = registroViewModel,
                    consultaViewModel = consultaViewModel
                )
            }
        }
    }
}
