package cl.duoc.pizzeriaapp.model

import cl.duoc.pizzeriaapp.data.crearMenu
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalTime

// Preferencias de entrega del pedido: valor por defecto, edición antes del reparto y eliminación
class PedidoEntregaTest {

    private val pepperoni = crearMenu().first { it.nombre == "Pepperoni" }
    private val conDireccion = Cliente("Ana Soto", "+56 9 12345678", "ana@mail.cl", "Los Aromos 456", id = 1)
    private val sinDireccion = Cliente("Pedro Rojas", "+56 9 87651234", "pedro@correo.cl", RETIRO_EN_LOCAL, id = 2)

    private fun pedido(cliente: Cliente = conDireccion, tipo: TipoEntrega = TipoEntrega.porDefecto(cliente)) =
        Pedido(1L, cliente, listOf(ItemPedido(pepperoni, 1)), tipoEntrega = tipo)

    @Test
    fun `por defecto se despacha si el cliente tiene direccion y se retira si no`() {
        assertEquals(TipoEntrega.DESPACHO, pedido(conDireccion).tipoEntrega)
        assertEquals(TipoEntrega.RETIRO, pedido(sinDireccion).tipoEntrega)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `no se puede pedir despacho para un cliente sin direccion`() {
        pedido(sinDireccion, TipoEntrega.DESPACHO)
    }

    @Test
    fun `antes del reparto se editan tipo, hora y notas`() {
        val pedido = pedido().apply { cambiarEstado(EstadoPedido.EN_PREPARACION) }
        val resultado = pedido.actualizarEntrega(TipoEntrega.RETIRO, LocalTime.of(20, 30), "Llamar al llegar")

        assertEquals(ResultadoOperacion.EXITOSA, resultado)
        assertTrue(pedido.esRetiroEnLocal())
        assertEquals("Retiro en local · a las 20:30", pedido.descripcionEntrega())
        assertEquals("Llamar al llegar", pedido.notas)
    }

    @Test
    fun `notas vacias quedan sin notas`() {
        val pedido = pedido()
        pedido.actualizarEntrega(TipoEntrega.DESPACHO, null, "  ")
        assertNull(pedido.notas)
        assertEquals("Despacho a domicilio · lo antes posible", pedido.descripcionEntrega())
    }

    @Test
    fun `un cliente sin direccion no puede cambiar a despacho`() {
        assertEquals(ResultadoOperacion.SIN_DIRECCION, pedido(sinDireccion).actualizarEntrega(TipoEntrega.DESPACHO, null, null))
    }

    @Test
    fun `un pedido en camino ya no se edita`() {
        val pedido = pedido().apply {
            cambiarEstado(EstadoPedido.LISTO)
            cambiarEstado(EstadoPedido.EN_CAMINO)
        }
        assertFalse(pedido.puedeEditarseEntrega)
        assertEquals(ResultadoOperacion.NO_EDITABLE, pedido.actualizarEntrega(TipoEntrega.RETIRO, null, null))
    }

    @Test
    fun `solo los pedidos cancelados o rechazados se pueden eliminar`() {
        assertFalse(pedido().puedeEliminarse)
        assertTrue(pedido().apply { cancelar() }.puedeEliminarse)
        assertTrue(pedido().apply { cambiarEstado(EstadoPedido.RECHAZADO) }.puedeEliminarse)
        assertFalse(pedido().apply { cambiarEstado(EstadoPedido.ENTREGADO) }.puedeEliminarse)
    }
}
