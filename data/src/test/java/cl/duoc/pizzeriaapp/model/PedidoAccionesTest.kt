package cl.duoc.pizzeriaapp.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Reglas de los botones del listado: qué pedidos se pueden avanzar y cancelar
class PedidoAccionesTest {

    private val cliente = Cliente("Ana Soto", "+56 9 12345678", "ana.soto@mail.cl", "Los Aromos 456")
    private val pizza = Pizza("Pepperoni", 8990, mapOf(Ingredientes.MASA to 1))

    private fun pedidoEn(estado: EstadoPedido) =
        Pedido(1005L, cliente, listOf(ItemPedido(pizza, 1))).apply { cambiarEstado(estado) }

    @Test
    fun `se cancela antes de salir a reparto y queda en un estado final`() {
        listOf(EstadoPedido.EN_PREPARACION, EstadoPedido.LISTO).forEach { estado ->
            val pedido = pedidoEn(estado)
            assertTrue(pedido.cancelar())
            assertEquals(EstadoPedido.CANCELADO, pedido.estado)
            assertTrue(pedido.estado.esFinal)
        }
    }

    @Test
    fun `un pedido en camino o finalizado no se puede cancelar`() {
        listOf(EstadoPedido.EN_CAMINO, EstadoPedido.ENTREGADO, EstadoPedido.RECHAZADO).forEach { estado ->
            val pedido = pedidoEn(estado)
            assertFalse(pedido.puedeCancelarse)
            assertFalse(pedido.cancelar())
            assertEquals(estado, pedido.estado)
        }
    }

    @Test
    fun `solo avanzan los pedidos en preparacion, listos o en camino`() {
        assertTrue(pedidoEn(EstadoPedido.EN_PREPARACION).puedeAvanzar)
        assertTrue(pedidoEn(EstadoPedido.LISTO).puedeAvanzar)
        assertTrue(pedidoEn(EstadoPedido.EN_CAMINO).puedeAvanzar)
        assertFalse(pedidoEn(EstadoPedido.ENTREGADO).puedeAvanzar)
        assertFalse(pedidoEn(EstadoPedido.CANCELADO).puedeAvanzar)
    }
}
