package cl.duoc.pizzeriaapp.app

import cl.duoc.pizzeriaapp.data.crearInventario
import cl.duoc.pizzeriaapp.data.crearMenu
import cl.duoc.pizzeriaapp.data.crearRepartidores
import cl.duoc.pizzeriaapp.model.Pedido
import cl.duoc.pizzeriaapp.model.Producto
import cl.duoc.pizzeriaapp.model.Repartidor
import cl.duoc.pizzeriaapp.model.ResultadoOperacion
import cl.duoc.pizzeriaapp.service.Inventario
import cl.duoc.pizzeriaapp.service.RegistroActividades
import cl.duoc.pizzeriaapp.service.Registro
import java.time.LocalDateTime

// Estado de una jornada: inventario, menú, repartidores, registro de clientes/catálogo y pedidos del día
// Gestión de pedidos usa una jornada durante toda la sesión; cada demostración crea una nueva,  así las entradas de prueba no afectan la operación real
// reloj: hora de los eventos del historial (inyectable en las pruebas)
class Jornada(primerIdPedido: Long = 1001L, reloj: () -> LocalDateTime = LocalDateTime::now) {
    val inventario: Inventario = crearInventario()
    val menu: List<Producto> = crearMenu()
    val repartidores: List<Repartidor> = crearRepartidores()
    val registro = Registro()
    // Historial de interacciones de la jornada (pedidos y clientes)
    val actividades = RegistroActividades(reloj)

    private val pedidos = mutableListOf<Pedido>()
    private var siguienteId = primerIdPedido

    init {
        menu.forEach { registro.agregarAlCatalogo(it) }
    }

    fun proximoIdPedido(): Long = siguienteId

    // Guarda el pedido en la jornada (también los rechazados) y avanza el correlativo
    fun agregarPedido(pedido: Pedido) {
        pedidos.add(pedido)
        if (pedido.idPedido >= siguienteId) siguienteId = pedido.idPedido + 1
    }

    fun pedidosDelDia(): Array<Pedido> = pedidos.toTypedArray()

    fun buscarPedido(id: Long): Pedido? = pedidos.find { it.idPedido == id }

    // Un cliente con pedidos sin finalizar no se elimina (quedarían pedidos en curso sin cliente)
    // Sus pedidos finalizados se conservan en el listado como historial
    fun eliminarCliente(idCliente: Int): ResultadoOperacion {
        if (registro.buscarCliente(idCliente) == null) return ResultadoOperacion.NO_ENCONTRADO
        if (pedidos.any { it.cliente.id == idCliente && !it.estado.esFinal }) return ResultadoOperacion.CON_PEDIDOS_ACTIVOS
        registro.eliminarCliente(idCliente)
        return ResultadoOperacion.EXITOSA
    }

    // Solo pedidos cancelados o rechazados (los demás se cancelan primero; los entregados son historial)
    fun eliminarPedido(id: Long): ResultadoOperacion {
        val pedido = buscarPedido(id) ?: return ResultadoOperacion.NO_ENCONTRADO
        if (!pedido.puedeEliminarse) return ResultadoOperacion.NO_ELIMINABLE
        pedidos.remove(pedido)
        return ResultadoOperacion.EXITOSA
    }
}