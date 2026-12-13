package cl.duoc.pizzeriaapp.data

import cl.duoc.pizzeriaapp.model.Cliente
import cl.duoc.pizzeriaapp.model.EstadoPedido
import cl.duoc.pizzeriaapp.model.Ingredientes
import cl.duoc.pizzeriaapp.model.ItemPedido
import cl.duoc.pizzeriaapp.model.Pedido
import cl.duoc.pizzeriaapp.model.Pizza
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

// Totales y búsquedas que EstadoPizzeria entrega ya calculados a las vistas
class EstadoPizzeriaTest {

    private val cliente = Cliente("Ana Soto", "+56 9 12345678", "ana.soto@mail.cl", "Los Aromos 456")
    private val pizza = Pizza("Pepperoni", 10000, mapOf(Ingredientes.MASA to 1))
    private val repartidores = crearRepartidores()

    private fun pedido(id: Long, estado: EstadoPedido) =
        Pedido(id, cliente, listOf(ItemPedido(pizza, 1))).apply { cambiarEstado(estado) }

    private fun estadoCon(pedidos: List<Pedido>) =
        EstadoPizzeria(catalogo = emptyList(), pedidos = pedidos, clientes = listOf(cliente), repartidores = repartidores)

    @Test
    fun `los pedidos cancelados no suman al total vendido ni a los pedidos en curso`() {
        val entregado = pedido(1001L, EstadoPedido.ENTREGADO)
        val estado = estadoCon(
            listOf(entregado, pedido(1002L, EstadoPedido.EN_PREPARACION), pedido(1003L, EstadoPedido.CANCELADO))
        )

        assertEquals(1, estado.pedidosCancelados)
        assertEquals(1, estado.pedidosEnCurso)
        assertEquals(entregado.total * 2, estado.totalVendido)
    }

    @Test
    fun `encuentra el pedido por id y el que lleva cada repartidor`() {
        val enCamino = pedido(1002L, EstadoPedido.LISTO)
        val maria = repartidores.first { it.nombre == "María" }
        maria.tomarPedido(enCamino)
        val estado = estadoCon(listOf(pedido(1001L, EstadoPedido.ENTREGADO), enCamino))

        assertSame(enCamino, estado.buscarPedido(1002L))
        assertNull(estado.buscarPedido(9999L))
        assertSame(enCamino, estado.pedidoEnCaminoDe(maria))
        assertNull(estado.pedidoEnCaminoDe(repartidores.first { it.nombre == "Carlos" }))
    }
}
