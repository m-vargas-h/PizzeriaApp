package cl.duoc.pizzeriaapp.componentes.services

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import cl.duoc.pizzeriaapp.PizzeriaApplication
import cl.duoc.pizzeriaapp.model.EstadoPedido
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import cl.duoc.pizzeriaapp.componentes.notifications.NotificacionesPedido
import cl.duoc.pizzeriaapp.componentes.providers.PedidosContract
import cl.duoc.pizzeriaapp.componentes.receivers.PedidoActualizadoReceiver

// Started Service: sigue cada pedido que sale a reparto y notifica al cliente cuando va en camino y cuando llega
// Corre en primer plano (startForeground) para seguir funcionando aunque la app quede en segundo plano
// Usa el mismo PedidoRepository de AppContainer, así el pedido entregado se ve en todas las pantallas
class EntregaService : Service() {

    // Coroutines: el Job permite cancelar todas las entregas en curso al destruir el servicio
    private val serviceJob = SupervisorJob()
    private val serviceScope = CoroutineScope(Dispatchers.Main + serviceJob)

    // Pedidos que se están siguiendo (evita seguir dos veces el mismo pedido)
    private val entregasEnCurso = mutableSetOf<Long>()

    private val pedidoRepository by lazy {
        (application as PizzeriaApplication).container.pedidoRepository
    }

    override fun onCreate() {
        super.onCreate()
        NotificacionesPedido.crearCanales(this)
    }

    // Se llama cada vez que una Activity inicia el servicio con un pedido nuevo
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val idPedido = intent?.getLongExtra(EXTRA_ID_PEDIDO, SIN_PEDIDO) ?: SIN_PEDIDO
        val esNuevo = idPedido != SIN_PEDIDO && entregasEnCurso.add(idPedido)

        // Obligatorio tras startForegroundService: el servicio pasa a primer plano con su notificación fija
        iniciarPrimerPlano()

        if (!esNuevo) {
            detenerSiTermino()
            return START_NOT_STICKY
        }
        serviceScope.launch {
            try {
                seguirEntrega(idPedido)
            } catch (e: CancellationException) {
                // Cancelación normal (onDestroy cancela el scope): se relanza para no ocultarla
                throw e
            } catch (e: Exception) {
                // Un error en una entrega no detiene las demás ni cierra la app
                Log.e(TAG, "Error en entrega $idPedido", e)
            } finally {
                entregasEnCurso.remove(idPedido)
                detenerSiTermino()
            }
        }
        // START_NOT_STICKY: si el sistema mata el servicio no se recrea (los datos de la jornada viven en memoria)
        return START_NOT_STICKY
    }

    // En camino -> espera del reparto (simulada) -> entregado
    private suspend fun seguirEntrega(idPedido: Long) {
        val pedido = pedidoRepository.obtenerPedido(idPedido) ?: return
        if (pedido.estado != EstadoPedido.EN_CAMINO) return

        NotificacionesPedido.mostrar(
            this,
            idPedido.toInt(),
            "Pedido #$idPedido en camino",
            "Hola ${pedido.cliente.nombre}, tu pedido va en camino con ${pedido.repartidor?.nombre ?: "nuestro repartidor"}."
        )

        // Aviso automático al cliente cuando el pedido está próximo a llegar (condición: queda poco trayecto)
        delay(TIEMPO_REPARTO_MS - AVISO_PROXIMO_MS)
        if (pedidoRepository.obtenerPedido(idPedido)?.estado == EstadoPedido.EN_CAMINO) {
            NotificacionesPedido.mostrar(
                this,
                idPedido.toInt(),
                "Pedido #$idPedido está por llegar",
                "${pedido.cliente.nombre}, tu pedido llega en menos de ${AVISO_PROXIMO_MS / 1000} segundos. ¡Prepárate para recibirlo!"
            )
        }
        delay(AVISO_PROXIMO_MS)

        // Si el pedido ya se marcó entregado desde el listado, no se notifica dos veces
        if (pedidoRepository.entregarPedido(idPedido)) {
            NotificacionesPedido.mostrar(
                this,
                idPedido.toInt(),
                "Pedido #$idPedido entregado",
                "${pedido.cliente.nombre}, tu pedido llegó. ¡Buen provecho!"
            )
            // Aviso a la Activity visible (broadcast) y a quien observe el Content Provider (notifyChange)
            PedidoActualizadoReceiver.enviar(this)
            contentResolver.notifyChange(PedidosContract.CONTENT_URI, null)
        }
    }

    private fun iniciarPrimerPlano() {
        ServiceCompat.startForeground(
            this,
            ID_NOTIFICACION_SERVICIO,
            NotificacionesPedido.servicio(this, entregasEnCurso.size),
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC else 0
        )
    }

    // Sin entregas pendientes, el servicio se detiene solo (stopSelf); si quedan, se actualiza el contador
    private fun detenerSiTermino() {
        if (entregasEnCurso.isEmpty()) {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf()
        } else {
            iniciarPrimerPlano()
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    // No es un Bound Service: no se enlaza con otros componentes
    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val TAG = "EntregaService"
        private const val EXTRA_ID_PEDIDO = "extra_id_pedido"
        private const val SIN_PEDIDO = -1L
        private const val ID_NOTIFICACION_SERVICIO = 1
        // Tiempo simulado del reparto
        private const val TIEMPO_REPARTO_MS = 15_000L
        // Aviso de "próximo a llegar" antes de la entrega (dentro del tiempo de reparto)
        private const val AVISO_PROXIMO_MS = 5_000L

        // Intent explícito hacia el servicio, con el id del pedido como extra
        fun iniciar(context: Context, idPedido: Long) {
            val intent = Intent(context, EntregaService::class.java).putExtra(EXTRA_ID_PEDIDO, idPedido)
            ContextCompat.startForegroundService(context, intent)
        }
    }
}
