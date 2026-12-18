package cl.duoc.pizzeriaapp

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import cl.duoc.pizzeriaapp.componentes.notifications.registrarPermisoNotificaciones
import cl.duoc.pizzeriaapp.model.Rol
import cl.duoc.pizzeriaapp.model.SIN_ID
import cl.duoc.pizzeriaapp.ui.screens.PortalClienteRoute
import cl.duoc.pizzeriaapp.ui.theme.PizzeriaAppTheme
import cl.duoc.pizzeriaapp.ui.viewmodel.PizzeriaViewModelFactory
import cl.duoc.pizzeriaapp.ui.viewmodel.PortalClienteViewModel

// Portal del cliente: sus pedidos en curso (seguimiento en vivo), su historial y las promociones
// Solo para sesiones con rol CLIENTE; el personal y quien no tiene sesión se redirigen
class ClienteActivity : ComponentActivity() {

    private val container by lazy { (application as PizzeriaApplication).container }

    // Id del registro del cliente enlazado a la cuenta (lo entrega la sesión)
    private val idCliente by lazy { container.authRepository.sesionActual()?.idCliente ?: SIN_ID }

    private val portalViewModel: PortalClienteViewModel by viewModels {
        PizzeriaViewModelFactory.crearPortal(container.resumenRepository, idCliente)
    }

    // Las promociones y los avisos de entrega llegan como notificaciones
    private val pedirPermisoNotificaciones = registrarPermisoNotificaciones()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val sesion = container.authRepository.sesionActual()
        when {
            sesion == null -> return irA(LoginActivity::class.java)
            sesion.rol != Rol.CLIENTE -> return irA(MainActivity::class.java)
        }

        enableEdgeToEdge()
        if (savedInstanceState == null) pedirPermisoNotificaciones()

        setContent {
            PizzeriaAppTheme {
                PortalClienteRoute(viewModel = portalViewModel, onCerrarSesion = ::cerrarSesion)
            }
        }
    }

    private fun cerrarSesion() {
        container.authRepository.cerrarSesion()
        irA(LoginActivity::class.java)
    }

    // NEW_TASK + CLEAR_TASK: con atrás no se vuelve a esta pantalla
    private fun irA(destino: Class<out Activity>) {
        startActivity(Intent(this, destino).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        finish()
    }
}
