package cl.duoc.pizzeriaapp.ui.viewmodel

import cl.duoc.pizzeriaapp.data.EstadoPizzeria
import cl.duoc.pizzeriaapp.data.crearMenu
import cl.duoc.pizzeriaapp.data.repository.ClienteRepository
import cl.duoc.pizzeriaapp.data.repository.PedidoRepository
import cl.duoc.pizzeriaapp.data.repository.ProductoRepository
import cl.duoc.pizzeriaapp.data.repository.ResumenRepository
import cl.duoc.pizzeriaapp.model.Cliente
import cl.duoc.pizzeriaapp.model.EstadoPedido
import cl.duoc.pizzeriaapp.model.ItemPedido
import cl.duoc.pizzeriaapp.model.Pedido
import cl.duoc.pizzeriaapp.model.Producto
import cl.duoc.pizzeriaapp.model.RETIRO_EN_LOCAL
import cl.duoc.pizzeriaapp.utils.CORREO_POR_DEFECTO
import cl.duoc.pizzeriaapp.utils.TELEFONO_POR_DEFECTO
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// Repositorios falsos: implementan las mismas interfaces que los reales, con datos controlados
// Gracias a las interfaces (DIP), los ViewModels se prueban sin la jornada real ni sus demoras

fun clienteDePrueba(nombre: String = "Ana Pérez", correo: String = "ana@mail.cl") =
    Cliente(nombre, "+56 9 11111111", correo, "Los Aromos 123")

fun estadoDePrueba(clientes: List<Cliente> = listOf(clienteDePrueba())) = EstadoPizzeria(
    catalogo = crearMenu(),
    pedidos = emptyList(),
    clientes = clientes,
    repartidores = emptyList()
)

// fallar = true simula un error inesperado de la fuente de datos (por ejemplo, sin conexión)
private fun errorSimulado(): Nothing = throw IllegalStateException("Fuente de datos no disponible")

// datos: lo que devolverá la próxima carga o resumen; estado: lo publicado (null hasta la primera carga)
class FakeResumenRepository(
    var datos: EstadoPizzeria = estadoDePrueba(),
    private val demoraMs: Long = 0L,
    var fallar: Boolean = false
) : ResumenRepository {

    private val _estado = MutableStateFlow<EstadoPizzeria?>(null)
    override val estado: StateFlow<EstadoPizzeria?> = _estado.asStateFlow()

    override suspend fun cargarDatosIniciales(): EstadoPizzeria = publicar()

    override suspend fun generarResumen(): EstadoPizzeria = publicar()

    // Simula un cambio hecho por otro ViewModel o por EntregaService: se publica sin que nadie lo pida
    fun cambiarDatos(nuevos: EstadoPizzeria) {
        datos = nuevos
        _estado.value = nuevos
    }

    private suspend fun publicar(): EstadoPizzeria {
        delay(demoraMs)
        if (fallar) errorSimulado()
        _estado.value = datos
        return datos
    }
}

// Imita al Registro real: datos vacíos toman valores por defecto y un cliente repetido no se duplica
class FakeClienteRepository(var fallar: Boolean = false) : ClienteRepository {

    private val clientes = mutableListOf<Cliente>()

    override suspend fun registrarCliente(nombre: String, telefono: String, correo: String, direccion: String): Cliente {
        if (fallar) errorSimulado()
        val cliente = Cliente(
            nombre,
            telefono.ifBlank { TELEFONO_POR_DEFECTO },
            correo.ifBlank { CORREO_POR_DEFECTO },
            direccion.ifBlank { RETIRO_EN_LOCAL },
            id = clientes.size + 1
        )
        return clientes.find { it == cliente } ?: cliente.also { clientes.add(it) }
    }

    override suspend fun obtenerClientes(): List<Cliente> = clientes.toList()
}

// rechazar = true simula falta de ingredientes en el inventario
class FakePedidoRepository(var rechazar: Boolean = false, var fallar: Boolean = false) : PedidoRepository {

    private val pedidos = mutableListOf<Pedido>()

    // sinRepartidores = true simula que un pedido Listo no puede salir a reparto
    var sinRepartidores: Boolean = false

    override suspend fun crearPedido(cliente: Cliente, producto: Producto, cantidad: Int, notas: String): Pedido {
        if (fallar) errorSimulado()
        // ItemPedido valida la cantidad igual que en la app real (IllegalArgumentException)
        val pedido = Pedido(
            idPedido = 1001L + pedidos.size,
            cliente = cliente,
            items = listOf(ItemPedido(producto, cantidad)),
            notas = notas.ifBlank { null }
        )
        pedido.cambiarEstado(if (rechazar) EstadoPedido.RECHAZADO else EstadoPedido.EN_PREPARACION)
        pedidos.add(pedido)
        return pedido
    }

    override suspend fun obtenerPedidos(): List<Pedido> = pedidos.toList()

    override suspend fun obtenerPedido(idPedido: Long): Pedido? = pedidos.find { it.idPedido == idPedido }

    // Mismas etapas que avanzarPedido, sin inventario ni repartidores reales
    override suspend fun avanzarEstado(idPedido: Long): Pedido? {
        if (fallar) errorSimulado()
        return obtenerPedido(idPedido)?.also { pedido ->
            when (pedido.estado) {
                EstadoPedido.EN_PREPARACION -> pedido.cambiarEstado(EstadoPedido.LISTO)
                EstadoPedido.LISTO -> if (!sinRepartidores) pedido.cambiarEstado(EstadoPedido.EN_CAMINO)
                EstadoPedido.EN_CAMINO -> pedido.cambiarEstado(EstadoPedido.ENTREGADO)
                else -> Unit
            }
        }
    }

    override suspend fun cancelarPedido(idPedido: Long): Pedido? {
        if (fallar) errorSimulado()
        return obtenerPedido(idPedido)?.also { it.cancelar() }
    }

    override suspend fun entregarPedido(idPedido: Long): Boolean =
        obtenerPedido(idPedido)?.let { it.estado == EstadoPedido.EN_CAMINO && it.cambiarEstado(EstadoPedido.ENTREGADO) } ?: false
}

class FakeProductoRepository(
    private val catalogo: List<Producto> = crearMenu(),
    var fallar: Boolean = false
) : ProductoRepository {

    override suspend fun obtenerCatalogo(): List<Producto> {
        if (fallar) errorSimulado()
        return catalogo
    }
}
