package cl.duoc.pizzeriaapp.data.repository

import cl.duoc.pizzeriaapp.data.FuenteDatosPizzeria
import cl.duoc.pizzeriaapp.model.Cliente
import cl.duoc.pizzeriaapp.model.EstadoPedido
import cl.duoc.pizzeriaapp.model.ItemPedido
import cl.duoc.pizzeriaapp.model.Pedido
import cl.duoc.pizzeriaapp.model.Producto
import cl.duoc.pizzeriaapp.service.avanzarPedido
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

    override suspend fun obtenerPedido(idPedido: Long): Pedido? =
        fuente.ejecutar(0L) { it.buscarPedido(idPedido) }

    override suspend fun avanzarEstado(idPedido: Long): Pedido? =
        fuente.ejecutar(DEMORA_ACTUALIZACION_MS) { jornada ->
            jornada.buscarPedido(idPedido)?.also { avanzarPedido(it, jornada.repartidores) }
        }

    override suspend fun cancelarPedido(idPedido: Long): Pedido? =
        fuente.ejecutar(DEMORA_ACTUALIZACION_MS) { jornada ->
            jornada.buscarPedido(idPedido)?.also { it.cancelar() }
        }

    // Si el pedido ya se entregó a mano desde el listado (o se canceló), el servicio no lo vuelve a entregar
    override suspend fun entregarPedido(idPedido: Long): Boolean =
        fuente.ejecutar(0L) { jornada ->
            val pedido = jornada.buscarPedido(idPedido)
            if (pedido == null || pedido.estado != EstadoPedido.EN_CAMINO) false
            else avanzarPedido(pedido, jornada.repartidores) == EstadoPedido.ENTREGADO
        }

    companion object {
        private const val DEMORA_PEDIDO_MS = 1000L
        private const val DEMORA_ACTUALIZACION_MS = 600L
    }
}
