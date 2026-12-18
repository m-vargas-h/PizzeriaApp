package cl.duoc.pizzeriaapp.data.repository

import cl.duoc.pizzeriaapp.app.Jornada
import cl.duoc.pizzeriaapp.data.FuenteDatosPizzeria
import cl.duoc.pizzeriaapp.model.EstadoPedido
import cl.duoc.pizzeriaapp.model.EventoActividad
import cl.duoc.pizzeriaapp.model.TipoEntrega
import cl.duoc.pizzeriaapp.model.TipoEvento
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

// Registro de actividades: cada operación de los repositorios deja eventos con hora y responsable
class HistorialTest {

    private val ahora = LocalDateTime.of(2026, 12, 18, 20, 0)
    private val fuente = FuenteDatosPizzeria(jornada = Jornada(reloj = { ahora }), responsable = { "Camila Muñoz" })
    private val clientes = ClienteRepositoryImpl(fuente)
    private val productos = ProductoRepositoryImpl(fuente)
    private val pedidos = PedidoRepositoryImpl(fuente)
    private val resumen = ResumenRepositoryImpl(fuente)

    private fun eventos() = resumen.estado.value!!.actividades
    private fun eventosDe(idPedido: Long) = resumen.estado.value!!.historialDePedido(idPedido)

    private suspend fun pedidoNuevo() =
        pedidos.crearPedido(clientes.obtenerClientes().first(), productos.obtenerCatalogo().first { it.nombre == "Pepperoni" }, 1, "")

    @Test
    fun `los pedidos precargados tienen su historial con la fecha del pedido`() = runBlocking {
        resumen.cargarDatosIniciales()
        val historial = eventosDe(1001L)
        assertEquals(TipoEvento.PEDIDO_CREADO, historial.first().tipo)
        assertEquals(LocalDate.of(2026, 11, 5), historial.first().fechaHora.toLocalDate())
        assertEquals(EventoActividad.RESPONSABLE_DATOS_INICIALES, historial.first().responsable)
        // #1004 queda rechazado por falta de champiñones
        assertEquals(EstadoPedido.RECHAZADO, eventosDe(1004L).last().estado)
    }

    @Test
    fun `crear un pedido registra la creacion y la aceptacion con el responsable`() = runBlocking {
        val pedido = pedidoNuevo()
        val historial = eventosDe(pedido.idPedido)

        assertEquals(listOf(TipoEvento.PEDIDO_CREADO, TipoEvento.CAMBIO_ESTADO), historial.map { it.tipo })
        assertEquals("Pedido #${pedido.idPedido}: Pendiente → En preparación", historial.last().descripcion)
        assertTrue(historial.all { it.responsable == "Camila Muñoz" && it.fechaHora == ahora })
    }

    @Test
    fun `despachar registra el cambio de estado y el repartidor asignado`() = runBlocking {
        val pedido = pedidoNuevo()
        pedidos.avanzarEstado(pedido.idPedido)   // En preparación -> Listo
        val despachado = pedidos.avanzarEstado(pedido.idPedido)!!   // Listo -> En camino con el repartidor más cercano libre

        val ultimos = eventosDe(pedido.idPedido).takeLast(2)
        assertEquals(listOf(TipoEvento.CAMBIO_ESTADO, TipoEvento.REPARTIDOR_ASIGNADO), ultimos.map { it.tipo })
        assertEquals("Pedido #${pedido.idPedido} asignado a ${despachado.repartidor?.nombre}", ultimos.last().descripcion)
    }

    @Test
    fun `la entrega del servicio queda a nombre del servicio`() = runBlocking {
        pedidos.entregarPedido(1002L)   // precargado en camino
        val ultimo = eventosDe(1002L).last()
        assertEquals(EstadoPedido.ENTREGADO, ultimo.estado)
        assertEquals(EventoActividad.RESPONSABLE_SERVICIO, ultimo.responsable)
    }

    @Test
    fun `cancelar, editar la entrega y eliminar quedan registrados`() = runBlocking {
        val pedido = pedidoNuevo()
        pedidos.actualizarEntrega(pedido.idPedido, TipoEntrega.RETIRO, LocalTime.of(21, 0), "")
        pedidos.cancelarPedido(pedido.idPedido)
        pedidos.eliminarPedido(pedido.idPedido)

        val tipos = eventosDe(pedido.idPedido).map { it.tipo }
        assertEquals(
            listOf(TipoEvento.ENTREGA_EDITADA, TipoEvento.CAMBIO_ESTADO, TipoEvento.PEDIDO_ELIMINADO),
            tipos.takeLast(3)
        )
        // El pedido ya no está en el listado, pero su historial se conserva
        assertTrue(pedidos.obtenerPedido(pedido.idPedido) == null)
    }

    @Test
    fun `una operacion rechazada no deja eventos`() = runBlocking {
        resumen.cargarDatosIniciales()
        val antes = eventos().size
        pedidos.eliminarPedido(1003L)                                            // Listo: no se elimina
        pedidos.actualizarEntrega(1002L, TipoEntrega.RETIRO, null, "")           // En camino: no se edita
        assertEquals(antes, eventos().size)
    }

    @Test
    fun `el historial del cliente incluye sus datos y sus pedidos`() = runBlocking {
        val cliente = clientes.registrarCliente("Camila Torres", "912345678", "camila@mail.cl", "Los Pinos 12")
        clientes.actualizarCliente(cliente.id, "Camila Torres", "912345678", "camila@mail.cl", "Los Pinos 12", "Sin cebolla")
        pedidos.crearPedido(cliente, productos.obtenerCatalogo().first { it.nombre == "Pepperoni" }, 1, "")
        // Registrar de nuevo al mismo cliente (duplicado) no es una actividad
        clientes.registrarCliente("Camila Torres", "912345678", "camila@mail.cl", "Los Pinos 12")

        val historial = resumen.estado.value!!.historialDeCliente(cliente.id)
        // El más reciente primero
        assertEquals(
            listOf(TipoEvento.CAMBIO_ESTADO, TipoEvento.PEDIDO_CREADO, TipoEvento.CLIENTE_ACTUALIZADO, TipoEvento.CLIENTE_REGISTRADO),
            historial.map { it.tipo }
        )
    }

    @Test
    fun `eliminar un cliente queda en el historial`() = runBlocking {
        val cliente = clientes.registrarCliente("Luis Mora", "987654321", "luis@mail.cl", "")
        clientes.eliminarCliente(cliente.id)
        assertEquals(TipoEvento.CLIENTE_ELIMINADO, eventos().last().tipo)
    }
}
