package cl.duoc.pizzeriaapp.data.repository

import cl.duoc.pizzeriaapp.data.FuenteDatosPizzeria
import cl.duoc.pizzeriaapp.model.EstadoPedido
import cl.duoc.pizzeriaapp.model.IngredienteExtra
import cl.duoc.pizzeriaapp.model.ResultadoOperacion
import cl.duoc.pizzeriaapp.model.SolicitudPedido
import cl.duoc.pizzeriaapp.model.TamanoPizza
import cl.duoc.pizzeriaapp.model.TipoEntrega
import cl.duoc.pizzeriaapp.model.RETIRO_EN_LOCAL
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalTime

// Repositorios sobre una misma fuente: JUnit crea una instancia nueva de la clase por cada prueba,
// así cada prueba parte con una jornada limpia
class RepositoriosTest {

    private val fuente = FuenteDatosPizzeria()
    private val clientes: ClienteRepository = ClienteRepositoryImpl(fuente)
    private val productos: ProductoRepository = ProductoRepositoryImpl(fuente)
    private val pedidos: PedidoRepository = PedidoRepositoryImpl(fuente)
    private val resumen: ResumenRepository = ResumenRepositoryImpl(fuente)

    @Test
    fun `el estado inicial tiene 4 clientes y 4 pedidos`() = runBlocking {
        val estado = resumen.cargarDatosIniciales()
        assertEquals(4, estado.totalClientes)
        assertEquals(4, estado.totalPedidos)
        assertEquals("Sofía Díaz", estado.ultimoCliente?.nombre)
    }

    @Test
    fun `cargar dos veces no duplica los datos`() = runBlocking {
        resumen.cargarDatosIniciales()
        assertEquals(4, resumen.cargarDatosIniciales().totalPedidos)
    }

    @Test
    fun `cualquier repositorio carga los datos iniciales al primer uso`() = runBlocking {
        assertEquals(4, clientes.obtenerClientes().size)
        assertTrue(productos.obtenerCatalogo().isNotEmpty())
    }

    @Test
    fun `registrar un cliente se refleja en el estado observable del resumen`() = runBlocking {
        resumen.cargarDatosIniciales()
        val cliente = clientes.registrarCliente("Camila Torres", "912345678", "camila@mail.cl", "")
        // StateFlow: el resumen ve el cambio hecho por otro repositorio sin pedir un refresco
        val estado = resumen.estado.value!!
        assertEquals(5, estado.totalClientes)
        assertEquals("Camila Torres", estado.ultimoCliente?.nombre)
        assertEquals(RETIRO_EN_LOCAL, cliente.direccion)
    }

    @Test
    fun `crear un pedido usa el siguiente correlativo y suma al total`() = runBlocking {
        val pepperoni = productos.obtenerCatalogo().first { it.nombre == "Pepperoni" }
        val pedido = pedidos.crearPedido(clientes.obtenerClientes().first(), pepperoni, 1, "")
        assertEquals(1005L, pedido.idPedido)
        assertEquals(EstadoPedido.EN_PREPARACION, pedido.estado)
        assertEquals(5, pedidos.obtenerPedidos().size)
    }

    @Test
    fun `un pedido sin ingredientes suficientes queda rechazado`() = runBlocking {
        val vegetariana = productos.obtenerCatalogo().first { it.nombre == "Vegetariana" }
        // Quedan 3 champiñones después de los pedidos precargados; 2 vegetarianas necesitan 4
        val pedido = pedidos.crearPedido(clientes.obtenerClientes().first(), vegetariana, 2, "")
        assertEquals(EstadoPedido.RECHAZADO, pedido.estado)
    }

    // --- Acciones del listado y entrega (semana 8) ---

    @Test
    fun `despachar el pedido 1003 de retiro en local lo entrega`() = runBlocking {
        // #1003 (Pedro Rojas, sin dirección) parte Listo
        val pedido = pedidos.avanzarEstado(1003L)
        assertEquals(EstadoPedido.ENTREGADO, pedido?.estado)
    }

    @Test
    fun `cancelar un pedido en preparacion lo deja cancelado`() = runBlocking {
        val pepperoni = productos.obtenerCatalogo().first { it.nombre == "Pepperoni" }
        val nuevo = pedidos.crearPedido(clientes.obtenerClientes().first(), pepperoni, 1, "")

        assertEquals(EstadoPedido.CANCELADO, pedidos.cancelarPedido(nuevo.idPedido)?.estado)
        assertEquals(1, resumen.estado.value!!.pedidosCancelados)
    }

    @Test
    fun `el estado observable es null antes de la primera operacion`() {
        assertNull(resumen.estado.value)
    }

    @Test
    fun `cada operacion publica una version nueva aunque los pedidos sean los mismos objetos`() = runBlocking {
        resumen.cargarDatosIniciales()
        val antes = resumen.estado.value!!
        // Entregar cambia el estado dentro del mismo objeto Pedido (como hace EntregaService)
        pedidos.entregarPedido(1002L)
        val despues = resumen.estado.value!!
        assertTrue(despues.version > antes.version)
        assertEquals(EstadoPedido.ENTREGADO, despues.buscarPedido(1002L)?.estado)
    }

    @Test
    fun `entregarPedido solo entrega pedidos en camino y una sola vez`() = runBlocking {
        // #1002 parte En camino y #1003 Listo
        assertTrue(pedidos.entregarPedido(1002L))
        assertFalse(pedidos.entregarPedido(1002L))
        assertFalse(pedidos.entregarPedido(1003L))
        assertEquals(EstadoPedido.ENTREGADO, pedidos.obtenerPedido(1002L)?.estado)
    }

    @Test
    fun `un id inexistente no se encuentra ni se actualiza`() = runBlocking {
        assertNull(pedidos.obtenerPedido(9999L))
        assertNull(pedidos.avanzarEstado(9999L))
        assertNull(pedidos.cancelarPedido(9999L))
    }

    // --- CRUD de clientes y pedidos (EFT) ---

    @Test
    fun `un cliente con pedidos en curso no se elimina`() = runBlocking {
        // Ana tiene el #1002 en camino
        val ana = clientes.obtenerClientes().first { it.nombre == "Ana Soto" }
        assertEquals(ResultadoOperacion.CON_PEDIDOS_ACTIVOS, clientes.eliminarCliente(ana.id))
        assertEquals(4, clientes.obtenerClientes().size)
    }

    @Test
    fun `un cliente con pedidos finalizados se elimina y sus pedidos quedan en el historial`() = runBlocking {
        // Sofía solo tiene el #1004, rechazado
        val sofia = clientes.obtenerClientes().first { it.nombre == "Sofía Díaz" }
        assertEquals(ResultadoOperacion.EXITOSA, clientes.eliminarCliente(sofia.id))
        assertEquals(3, resumen.estado.value!!.totalClientes)
        assertEquals("Sofía Díaz", pedidos.obtenerPedido(1004L)?.cliente?.nombre)
    }

    @Test
    fun `actualizar un cliente se refleja en sus pedidos`() = runBlocking {
        val juan = clientes.obtenerClientes().first { it.nombre == "Juan Pérez" }
        val resultado = clientes.actualizarCliente(juan.id, "Juan Pablo Pérez", "", "juan@mail.com", "Av. Central 123", "")
        assertEquals(ResultadoOperacion.EXITOSA, resultado)
        assertEquals("Juan Pablo Pérez", pedidos.obtenerPedido(1001L)?.cliente?.nombre)
    }

    @Test
    fun `solo se eliminan pedidos cancelados o rechazados`() = runBlocking {
        assertEquals(ResultadoOperacion.NO_ELIMINABLE, pedidos.eliminarPedido(1003L))   // Listo
        assertEquals(ResultadoOperacion.EXITOSA, pedidos.eliminarPedido(1004L))         // Rechazado
        assertNull(pedidos.obtenerPedido(1004L))
        assertEquals(ResultadoOperacion.NO_ENCONTRADO, pedidos.eliminarPedido(1004L))
    }

    @Test
    fun `la entrega se edita antes del reparto`() = runBlocking {
        // #1003: Pedro (sin dirección) parte Listo
        assertEquals(ResultadoOperacion.SIN_DIRECCION, pedidos.actualizarEntrega(1003L, TipoEntrega.DESPACHO, null, ""))
        assertEquals(
            ResultadoOperacion.EXITOSA,
            pedidos.actualizarEntrega(1003L, TipoEntrega.RETIRO, LocalTime.of(21, 0), "Retira su hermano")
        )
        assertEquals(LocalTime.of(21, 0), pedidos.obtenerPedido(1003L)?.horaEntrega)
        // #1002 ya va en camino
        assertEquals(ResultadoOperacion.NO_EDITABLE, pedidos.actualizarEntrega(1002L, TipoEntrega.RETIRO, null, ""))
    }

    @Test
    fun `un pedido familiar con extras se crea con su detalle y precio`() = runBlocking {
        val catalogo = productos.obtenerCatalogo()
        val pepperoni = catalogo.first { it.nombre == "Pepperoni" }
        val extraQueso = catalogo.filterIsInstance<IngredienteExtra>().first { it.ingrediente == "Queso" }
        val solicitud = SolicitudPedido(
            cliente = clientes.obtenerClientes().first(),
            producto = pepperoni,
            cantidad = 1,
            tamano = TamanoPizza.FAMILIAR,
            extras = listOf(extraQueso),
            horaEntrega = LocalTime.of(20, 30)
        )
        val pedido = pedidos.crearPedido(solicitud)
        assertEquals(EstadoPedido.EN_PREPARACION, pedido.estado)
        assertEquals("1x Pepperoni Familiar + Queso", pedido.detalleProductos())
        assertEquals(14685L, pedido.subtotal)
    }
}
