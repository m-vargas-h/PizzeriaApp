package cl.duoc.pizzeriaapp

import android.os.Bundle
import cl.duoc.pizzeriaapp.componentes.notifications.registrarPermisoNotificaciones
import cl.duoc.pizzeriaapp.ui.navigation.Pantalla

// Pantalla principal (después del login): logotipo, resumen y botones hacia las demás Activities
class MainActivity : PizzeriaActivity() {
    override val pantalla = Pantalla.INICIO

    // Si se rechazó en el login, se vuelve a ofrecer al entrar (avisos de entrega)
    private val pedirPermisoNotificaciones = registrarPermisoNotificaciones()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // isFinishing: sin sesión, PizzeriaActivity ya redirigió al login
        if (savedInstanceState == null && !isFinishing) pedirPermisoNotificaciones()
    }
}
