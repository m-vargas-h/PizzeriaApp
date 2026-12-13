package cl.duoc.pizzeriaapp.service

import cl.duoc.pizzeriaapp.data.crearRepartidores
import cl.duoc.pizzeriaapp.model.Cliente
import cl.duoc.pizzeriaapp.model.EstadoPedido
import cl.duoc.pizzeriaapp.model.Ingredientes
import cl.duoc.pizzeriaapp.model.ItemPedido
import cl.duoc.pizzeriaapp.model.Pedido
import cl.duoc.pizzeriaapp.model.Pizza
import cl.duoc.pizzeriaapp.model.RETIRO_EN_LOCAL
import cl.duoc.pizzeriaapp.model.Repartidor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// avanzarPedido: cada llamada (botón Actualizar o EntregaService) avanza el pedido una sola etapa
class AvanzarPedidoTest {

    private val pizza = Pizza("Pepperoni", 8990, mapOf(Ingredientes.MASA to 1))
    private val conDomicilio = Cliente("Ana Soto", "+56 9 12345678", "ana.soto@mail.cl", "Los Aromos 456")
    private val retiroEnLocal = Cliente("Pedro Rojas", "87651234", "pedro@correo.cl", RETIRO_EN_LOCAL)

    // Carlos (4 km), María (1,5 km) y Luis (0,8 km, ocupado)
    private val repartidores = crearRepartidores()

    private fun pedidoEn(estado: EstadoPedido, cliente: Cliente = conDomicilio) =
        Pedido(1005L, cliente, listOf(ItemPedido(pizza, 1))).apply { cambiarEstado(estado) }

    @Test
    fun `un pedido en preparacion pasa a listo`() {
        val pedido = pedidoEn(EstadoPedido.EN_PREPARACION)
        assertEquals(EstadoPedido.LISTO, avanzarPedido(pedido, repartidores))
    }

    @Test
    fun `un pedido listo sale con el repartidor disponible mas cercano`() {
        val pedido = pedidoEn(EstadoPedido.LISTO)

        assertEquals(EstadoPedido.EN_CAMINO, avanzarPedido(pedido, repartidores))
        // Luis está más cerca pero ocupado: se asigna María
        assertEquals("María", pedido.repartidor?.nombre)
        assertFalse(pedido.repartidor!!.disponible)
    }

    @Test
    fun `un pedido listo de retiro en local queda entregado sin repartidor`() {
        val pedido = pedidoEn(EstadoPedido.LISTO, retiroEnLocal)

        assertEquals(EstadoPedido.ENTREGADO, avanzarPedido(pedido, repartidores))
        assertNull(pedido.repartidor)
    }

    @Test
    fun `sin repartidores disponibles el pedido sigue listo`() {
        val ocupados = listOf(Repartidor("Luis", "+56 9 55556666", "luis@pizzeria.cl", 0.8, disponible = false))
        val pedido = pedidoEn(EstadoPedido.LISTO)

        assertEquals(EstadoPedido.LISTO, avanzarPedido(pedido, ocupados))
        assertNull(pedido.repartidor)
    }

    @Test
    fun `un pedido en camino queda entregado y libera al repartidor`() {
        val pedido = pedidoEn(EstadoPedido.LISTO)
        avanzarPedido(pedido, repartidores)
        val repartidor = pedido.repartidor!!

        assertEquals(EstadoPedido.ENTREGADO, avanzarPedido(pedido, repartidores))
        assertTrue(repartidor.disponible)
    }

    @Test
    fun `un pedido cancelado no avanza`() {
        val pedido = pedidoEn(EstadoPedido.EN_PREPARACION)
        pedido.cancelar()

        assertEquals(EstadoPedido.CANCELADO, avanzarPedido(pedido, repartidores))
    }
}
