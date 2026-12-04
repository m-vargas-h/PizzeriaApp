package cl.duoc.pizzeriaapp.data.repository

import cl.duoc.pizzeriaapp.data.FuenteDatosPizzeria
import cl.duoc.pizzeriaapp.model.EstadoPedido
import cl.duoc.pizzeriaapp.model.RETIRO_EN_LOCAL
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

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
    fun `registrar un cliente se refleja en el resumen`() = runBlocking {
        resumen.cargarDatosIniciales()
        val cliente = clientes.registrarCliente("Camila Torres", "912345678", "camila@mail.cl", "")
        val estado = resumen.estadoActual()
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
}
