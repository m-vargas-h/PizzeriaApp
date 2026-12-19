package cl.duoc.pizzeriaapp.componentes.intents

import android.content.Intent
import android.net.Uri
import cl.duoc.pizzeriaapp.model.Pedido
import cl.duoc.pizzeriaapp.utils.formatearPesos

// Enlace de confirmación (pizzeriaapp://pedido/{id}) e intent implícito para compartir un pedido
object CompartirPedido {

    // Deben coincidir con el <data> del intent filter de ConfirmacionPedidoActivity
    private const val ESQUEMA = "pizzeriaapp"
    private const val HOST = "pedido"

    fun enlace(idPedido: Long): Uri = Uri.parse("$ESQUEMA://$HOST/$idPedido")

    // Id del pedido que viene en el enlace; null si el enlace no es de la app o no trae un número positivo
    // (pizzeriaapp://pedido/abc o pizzeriaapp://pedido/-5 muestran "El enlace no corresponde a un pedido")
    fun idDesdeEnlace(uri: Uri?): Long? =
        uri?.takeIf { it.scheme == ESQUEMA && it.host == HOST }?.lastPathSegment?.toLongOrNull()?.takeIf { it > 0 }

    // Intent implícito: ACTION_SEND con texto plano; el sistema ofrece las apps que pueden recibirlo
    // Si el cliente tiene correo válido, queda precargado como destinatario en las apps de correo
    fun intent(pedido: Pedido): Intent {
        val envio = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Pedido #${pedido.idPedido} - PizzeriaApp")
            putExtra(Intent.EXTRA_TEXT, texto(pedido))
            pedido.cliente.correoParaNotificar()?.let { putExtra(Intent.EXTRA_EMAIL, arrayOf(it)) }
        }
        return Intent.createChooser(envio, "Compartir pedido #${pedido.idPedido}")
    }

    private fun texto(pedido: Pedido): String = buildString {
        appendLine("Pedido #${pedido.idPedido} - PizzeriaApp")
        appendLine("Cliente: ${pedido.cliente.nombre}")
        appendLine("Estado: ${pedido.estado.descripcion}")
        appendLine("Productos: ${pedido.detalleProductos()}")
        appendLine("Entrega: ${pedido.descripcionEntrega()}")
        appendLine("Total: ${formatearPesos(pedido.total)} (IVA incluido)")
        appendLine("Repartidor: ${pedido.repartidor?.nombre ?: "Sin asignar"}")
        append("Ver confirmación: ${enlace(pedido.idPedido)}")
    }
}
