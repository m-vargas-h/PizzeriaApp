package cl.duoc.pizzeriaapp

import android.app.Application
import cl.duoc.pizzeriaapp.componentes.notifications.MonitorAlertas
import cl.duoc.pizzeriaapp.componentes.notifications.NotificacionesPedido
import cl.duoc.pizzeriaapp.model.Rol
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

// El contenedor vive mientras viva la app: no se recrea al rotar la pantalla ni al recrear la Activity
class PizzeriaApplication : Application() {

    val container: AppContainer by lazy { AppContainer(this) }

    // Scope de la aplicación: el monitor de alertas sigue activo aunque se cierren las Activities
    // SupervisorJob: un error en una tarea no cancela las demás
    private val scopeAplicacion = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        NotificacionesPedido.crearCanales(this)
        MonitorAlertas(
            context = this,
            estado = container.resumenRepository.estado,
            hayPersonal = { container.authRepository.sesionActual()?.rol == Rol.PERSONAL }
        ).iniciar(scopeAplicacion)
    }
}
