package cl.duoc.pizzeriaapp.componentes.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter

// Broadcast Receiver de evento propio de la app: EntregaService avisa que entregó un pedido
// y la Activity visible lo informa en un Snackbar (el listado ya se actualizó por el StateFlow de la jornada)
class PedidoActualizadoReceiver(private val onPedidoActualizado: () -> Unit) : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACCION_PEDIDO_ACTUALIZADO) onPedidoActualizado()
    }

    companion object {
        const val ACCION_PEDIDO_ACTUALIZADO = "cl.duoc.pizzeriaapp.action.PEDIDO_ACTUALIZADO"

        // Intent Filter: el receiver solo escucha la acción propia de la app
        fun filtro() = IntentFilter(ACCION_PEDIDO_ACTUALIZADO)

        // setPackage: el broadcast solo llega a esta app
        fun enviar(context: Context) {
            context.sendBroadcast(Intent(ACCION_PEDIDO_ACTUALIZADO).setPackage(context.packageName))
        }
    }
}
