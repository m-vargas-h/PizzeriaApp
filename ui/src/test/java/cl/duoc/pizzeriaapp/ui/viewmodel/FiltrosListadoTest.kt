package cl.duoc.pizzeriaapp.ui.viewmodel

import cl.duoc.pizzeriaapp.annotations.esPromocionable
import cl.duoc.pizzeriaapp.data.crearMenu
import cl.duoc.pizzeriaapp.data.crearRepartidores
import cl.duoc.pizzeriaapp.model.Repartidor
import cl.duoc.pizzeriaapp.model.CategoriaProducto
import cl.duoc.pizzeriaapp.model.Cliente
import cl.duoc.pizzeriaapp.model.EstadoPedido
import cl.duoc.pizzeriaapp.model.ItemPedido
import cl.duoc.pizzeriaapp.model.Pedido
import cl.duoc.pizzeriaapp.model.RETIRO_EN_LOCAL
import cl.duoc.pizzeriaapp.model.TamanoPizza
import cl.duoc.pizzeriaapp.model.TipoEntrega
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

// Búsqueda, filtros y orden de los listados (funciones puras) y su estado en los ViewModels
@OptIn(ExperimentalCoroutinesApi::class)
class FiltrosListadoTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val menu = crearMenu()
    private val pepperoni = menu.first { it.nombre == "Pepperoni" }       // $8.990
    private val vegetariana = menu.first { it.nombre == "Vegetariana" }   // $9.490
    private val bebida = menu.first { it.nombre == "Bebida 1.5L" }        // $2.490

    private val ana = Cliente("Ana Soto", "+56 9 12345678", "ana@mail.cl", "Los Aromos 456", id = 1, preferencias = "Sin champiñones")
    private val pedro = Cliente("Pedro Rojas", "+56 9 87651234", "pedro@correo.cl", RETIRO_EN_LOCAL, id = 2)

    // #1 Ana pepperoni familiar (en preparación) · #2 Pedro bebida (entregado, retiro) · #3 Ana vegetariana (cancelado)
    private val pedidos = listOf(
        Pedido(1L, ana, listOf(ItemPedido(pepperoni, 1, TamanoPizza.FAMILIAR))).apply { cambiarEstado(EstadoPedido.EN_PREPARACION) },
        Pedido(2L, pedro, listOf(ItemPedido(bebida, 1))).apply { cambiarEstado(EstadoPedido.ENTREGADO) },
        Pedido(3L, ana, listOf(ItemPedido(vegetariana, 1))).apply { cancelar() }
    )

    private fun ids(filtro: FiltroPedidos) = filtrarPedidos(pedidos, filtro).map { it.idPedido }

    // --- Pedidos ---

    @Test
    fun `sin filtros se muestran todos ordenados por numero`() {
        assertEquals(listOf(1L, 2L, 3L), ids(FiltroPedidos()))
        assertFalse(FiltroPedidos().activo)
    }

    @Test
    fun `la busqueda encuentra por numero, cliente o producto`() {
        assertEquals(listOf(2L), ids(FiltroPedidos(texto = "#2")))
        assertEquals(listOf(1L, 3L), ids(FiltroPedidos(texto = "ana")))
        assertEquals(listOf(1L), ids(FiltroPedidos(texto = "familiar")))
        assertTrue(ids(FiltroPedidos(texto = "hawaiana")).isEmpty())
    }

    @Test
    fun `los filtros por estado y entrega se combinan`() {
        assertEquals(listOf(1L, 2L), ids(FiltroPedidos(estados = setOf(EstadoPedido.EN_PREPARACION, EstadoPedido.ENTREGADO))))
        assertEquals(listOf(2L), ids(FiltroPedidos(entregas = setOf(TipoEntrega.RETIRO))))
        assertEquals(listOf(3L), ids(FiltroPedidos(texto = "ana", estados = setOf(EstadoPedido.CANCELADO))))
    }

    @Test
    fun `el orden por total y por recientes reordena sin ocultar`() {
        assertEquals(listOf(1L, 3L, 2L), ids(FiltroPedidos(orden = OrdenPedidos.TOTAL_MAYOR)))
        assertEquals(listOf(3L, 2L, 1L), ids(FiltroPedidos(orden = OrdenPedidos.RECIENTES)))
        assertFalse(FiltroPedidos(orden = OrdenPedidos.RECIENTES).activo)
    }

    @Test
    fun `limpiar quita los filtros y conserva el orden`() {
        val filtro = FiltroPedidos(texto = "ana", estados = setOf(EstadoPedido.CANCELADO), orden = OrdenPedidos.CLIENTE)
        assertEquals(FiltroPedidos(orden = OrdenPedidos.CLIENTE), filtro.limpio())
    }

    @Test
    fun `alternar agrega y quita una opcion`() {
        val estados = setOf(EstadoPedido.LISTO)
        assertEquals(setOf(EstadoPedido.LISTO, EstadoPedido.EN_CAMINO), estados.alternar(EstadoPedido.EN_CAMINO))
        assertTrue(estados.alternar(EstadoPedido.LISTO).isEmpty())
    }

    // --- Clientes y repartidores ---

    private val usuarios = listOf(ana, pedro) + crearRepartidores()   // Carlos, María, Luis

    @Test
    fun `usuarios se filtran por tipo`() {
        assertEquals(2, filtrarUsuarios(usuarios, FiltroUsuarios(tipos = setOf(TipoUsuario.CLIENTES))).size)
        assertEquals(3, filtrarUsuarios(usuarios, FiltroUsuarios(tipos = setOf(TipoUsuario.REPARTIDORES))).size)
    }

    @Test
    fun `la busqueda de usuarios incluye direccion y preferencias`() {
        assertEquals(listOf("Ana Soto"), filtrarUsuarios(usuarios, FiltroUsuarios(texto = "aromos")).map { it.nombre })
        assertEquals(listOf("Ana Soto"), filtrarUsuarios(usuarios, FiltroUsuarios(texto = "champiñones")).map { it.nombre })
        assertEquals(listOf("Carlos"), filtrarUsuarios(usuarios, FiltroUsuarios(texto = "carlos@")).map { it.nombre })
    }

    @Test
    fun `usuarios se ordenan por nombre`() {
        val nombres = filtrarUsuarios(usuarios, FiltroUsuarios(orden = OrdenUsuarios.NOMBRE_AZ)).map { it.nombre }
        assertEquals(listOf("Ana Soto", "Carlos", "Luis", "María", "Pedro Rojas"), nombres)
    }

    // --- Productos ---

    private val catalogo = menu.map { ProductoConsulta(it, esPromocionable(it)) }

    @Test
    fun `productos se filtran por categoria y promocion`() {
        val pizzas = filtrarProductos(catalogo, FiltroProductos(categorias = setOf(CategoriaProducto.PIZZA)))
        assertEquals(3, pizzas.size)
        assertTrue(filtrarProductos(catalogo, FiltroProductos(soloPromocion = true)).all { it.aplicaPromocion })
    }

    @Test
    fun `productos se ordenan por precio`() {
        val precios = filtrarProductos(catalogo, FiltroProductos(orden = OrdenProductos.PRECIO_MENOR)).map { it.producto.precio }
        assertEquals(precios.sorted(), precios)
    }

    @Test
    fun `la agrupacion sigue el orden de las categorias y omite las vacias`() {
        val grupos = agruparPorCategoria(filtrarProductos(catalogo, FiltroProductos(texto = "pepperoni")))
        // "Pepperoni" (pizza) y "Extra Pepperoni" (ingrediente adicional)
        assertEquals(listOf(CategoriaProducto.PIZZA, CategoriaProducto.INGREDIENTE), grupos.map { it.first })
    }

    // --- Filtros avanzados: rango de fechas y repartidor ---

    private val hoy = LocalDate.of(2026, 12, 18)
    private val maria = Repartidor("María", "+56 9 33334444", "maria@pizzeria.cl", 1.5)

    // #10 hoy, en camino con María · #11 hace 5 días · #12 hace 40 días
    private val pedidosConFechas = listOf(
        Pedido(10L, ana, listOf(ItemPedido(pepperoni, 1)), fecha = hoy).apply {
            cambiarEstado(EstadoPedido.LISTO)
            maria.tomarPedido(this)
        },
        Pedido(11L, ana, listOf(ItemPedido(pepperoni, 1)), fecha = hoy.minusDays(5)),
        Pedido(12L, pedro, listOf(ItemPedido(bebida, 1)), fecha = hoy.minusDays(40))
    )

    private fun idsConFecha(filtro: FiltroPedidos) = filtrarPedidos(pedidosConFechas, filtro, hoy).map { it.idPedido }

    @Test
    fun `el rango de fechas cuenta hacia atras desde hoy`() {
        assertEquals(listOf(10L), idsConFecha(FiltroPedidos(rango = RangoFecha.HOY)))
        assertEquals(listOf(10L, 11L), idsConFecha(FiltroPedidos(rango = RangoFecha.SEMANA)))
        assertEquals(listOf(10L, 11L, 12L), idsConFecha(FiltroPedidos(rango = RangoFecha.TRIMESTRE)))
    }

    @Test
    fun `se filtra por repartidor o por pedidos sin asignar`() {
        assertEquals(listOf(10L), idsConFecha(FiltroPedidos(repartidores = setOf("María"))))
        assertEquals(listOf(11L, 12L), idsConFecha(FiltroPedidos(repartidores = setOf(SIN_REPARTIDOR))))
    }

    @Test
    fun `los filtros avanzados cuentan como activos`() {
        val filtro = FiltroPedidos(rango = RangoFecha.MES, repartidores = setOf("María"))
        assertTrue(filtro.activo)
        assertEquals(2, filtro.avanzadosActivos)
        assertEquals(RangoFecha.TODAS, filtro.limpio().rango)
    }

    // --- Estado del filtro en los ViewModels ---

    @Test
    fun `MainViewModel conserva el filtro de pedidos y de usuarios`() = runTest(mainDispatcherRule.dispatcher) {
        val viewModel = MainViewModel(FakeResumenRepository())
        advanceUntilIdle()

        viewModel.cambiarFiltroPedidos(FiltroPedidos(texto = "1002"))
        viewModel.cambiarFiltroUsuarios(FiltroUsuarios(tipos = setOf(TipoUsuario.REPARTIDORES)))

        assertEquals("1002", viewModel.filtroPedidos.value.texto)
        assertEquals(setOf(TipoUsuario.REPARTIDORES), viewModel.filtroUsuarios.value.tipos)
    }

    @Test
    fun `ConsultaViewModel conserva el filtro del catalogo`() {
        val viewModel = ConsultaViewModel(FakeProductoRepository())
        viewModel.cambiarFiltro(FiltroProductos(categorias = setOf(CategoriaProducto.BEBIDA)))
        assertEquals(setOf(CategoriaProducto.BEBIDA), viewModel.filtro.value.categorias)
    }
}
