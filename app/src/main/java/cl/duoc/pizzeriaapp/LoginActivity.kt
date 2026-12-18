package cl.duoc.pizzeriaapp

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import cl.duoc.pizzeriaapp.componentes.notifications.registrarPermisoNotificaciones
import cl.duoc.pizzeriaapp.model.Rol
import cl.duoc.pizzeriaapp.model.Sesion
import cl.duoc.pizzeriaapp.ui.screens.LoginRoute
import cl.duoc.pizzeriaapp.ui.theme.PizzeriaAppTheme
import cl.duoc.pizzeriaapp.ui.viewmodel.AuthViewModel
import cl.duoc.pizzeriaapp.ui.viewmodel.PizzeriaViewModelFactory

// Punto de entrada (LAUNCHER): el personal entra a la gestión y los clientes a su portal
class LoginActivity : ComponentActivity() {

    private val container by lazy { (application as PizzeriaApplication).container }

    private val authViewModel: AuthViewModel by viewModels {
        PizzeriaViewModelFactory.crearAuth(container.authRepository)
    }

    // Se pide aquí porque el código de recuperación llega como notificación
    private val pedirPermisoNotificaciones = registrarPermisoNotificaciones()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Sesión guardada: entra directo sin volver a pedir credenciales
        container.authRepository.sesionActual()?.let {
            abrirSegunRol(it)
            return
        }

        enableEdgeToEdge()
        if (savedInstanceState == null) pedirPermisoNotificaciones()

        setContent {
            PizzeriaAppTheme {
                Scaffold { innerPadding ->
                    LoginRoute(
                        viewModel = authViewModel,
                        onSesionIniciada = ::abrirSegunRol,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }

    // finish(): con atrás desde la pantalla principal no se vuelve al login
    private fun abrirSegunRol(sesion: Sesion) {
        val destino = when (sesion.rol) {
            Rol.PERSONAL -> MainActivity::class.java
            Rol.CLIENTE -> ClienteActivity::class.java
        }
        startActivity(Intent(this, destino))
        finish()
    }
}
