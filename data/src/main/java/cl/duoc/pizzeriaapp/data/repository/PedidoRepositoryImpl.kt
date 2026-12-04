package cl.duoc.pizzeriaapp.data.repository

import cl.duoc.pizzeriaapp.data.FuenteDatosPizzeria
import cl.duoc.pizzeriaapp.model.Cliente
import cl.duoc.pizzeriaapp.model.EstadoPedido
import cl.duoc.pizzeriaapp.model.ItemPedido
import cl.duoc.pizzeriaapp.model.Pedido
import cl.duoc.pizzeriaapp.model.Producto
import cl.duoc.pizzeriaapp.service.procesarPedido

class PedidoRepositoryImpl(private val fuente: FuenteDatosPizzeria) : PedidoRepository {

    // Los mensajes de procesarPedido (inventario, notificaciones, despacho) se siguen viendo en Logcat
    override suspend fun crearPedido(cliente: Cliente, producto: Producto, cantidad: Int, notas: String): Pedido =
        fuente.ejecutar(DEMORA_PEDIDO_MS) { jornada ->
            val pedido = Pedido(
                idPedido = jornada.proximoIdPedido(),
                cliente = cliente,
                items = listOf(ItemPedido(producto, cantidad)),
                notas = notas.ifBlank { null }
            )
            jornada.agregarPedido(pedido)
            procesarPedido(pedido, jornada.inventario, jornada.repartidores, EstadoPedido.EN_PREPARACION)
            pedido
        }

    override suspend fun obtenerPedidos(): List<Pedido> =
        fuente.ejecutar(0L) { it.pedidosDelDia().toList() }

    companion object {
        private const val DEMORA_PEDIDO_MS = 1000L
    }
}
