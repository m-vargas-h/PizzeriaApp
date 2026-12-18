package cl.duoc.pizzeriaapp.componentes.notifications

import android.content.Context
import android.util.Log
import cl.duoc.pizzeriaapp.data.EstadoPizzeria
import cl.duoc.pizzeriaapp.service.ControlAlertas
import cl.duoc.pizzeriaapp.service.EvaluadorAlertas
import cl.duoc.pizzeriaapp.service.ReglasAlerta
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import java.time.LocalDateTime

// Notificaciones automáticas: revisa la jornada contra las condiciones predefinidas (EvaluadorAlertas)
// y publica cada alerta nueva una sola vez (ControlAlertas)
// Revisa cuando la jornada cambia (StateFlow) y además cada INTERVALO_MS, porque las condiciones de tiempo
// (pedido detenido, hora programada) se cumplen aunque nadie toque la app
// hayPersonal: las alertas del personal solo se envían con una sesión de personal iniciada
class MonitorAlertas(
    private val context: Context,
    private val estado: StateFlow<EstadoPizzeria?>,
    private val hayPersonal: () -> Boolean,
    private val reglas: ReglasAlerta = ReglasAlerta(),
    private val reloj: () -> LocalDateTime = LocalDateTime::now
) {
    private val control = ControlAlertas()
    private var trabajo: Job? = null

    // Corre en el scope de la aplicación: sigue revisando con la app en segundo plano mientras el proceso viva
    fun iniciar(scope: CoroutineScope) {
        if (trabajo?.isActive == true) return
        trabajo = scope.launch {
            combine(estado.filterNotNull(), pulsos()) { jornada, _ -> jornada }
                .collect { revisar(it) }
        }
    }

    private fun pulsos() = flow {
        while (true) {
            emit(Unit)
            delay(INTERVALO_MS)
        }
    }

    // Un error al evaluar o notificar no detiene el monitor: se registra y se intenta en la siguiente revisión
    private fun revisar(jornada: EstadoPizzeria) {
        try {
            val alertas = EvaluadorAlertas.evaluar(jornada, reloj(), reglas)
            control.nuevas(alertas, hayPersonal()).forEach { NotificacionesPedido.mostrarAlerta(context, it) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error al revisar las alertas", e)
        }
    }

    companion object {
        private const val TAG = "MonitorAlertas"
        const val INTERVALO_MS = 30_000L
    }
}
