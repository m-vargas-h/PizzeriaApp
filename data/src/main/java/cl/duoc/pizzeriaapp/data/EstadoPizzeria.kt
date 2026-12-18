package cl.duoc.pizzeriaapp.data

import cl.duoc.pizzeriaapp.model.Cliente
import cl.duoc.pizzeriaapp.model.EstadoPedido
import cl.duoc.pizzeriaapp.model.EventoActividad
import cl.duoc.pizzeriaapp.model.Pedido
import cl.duoc.pizzeriaapp.model.Producto
import cl.duoc.pizzeriaapp.model.Repartidor
import cl.duoc.pizzeriaapp.model.Usuario

// Fotografía de la jornada que se entrega a la UI: listas de solo lectura
// Cada cambio en la jornada genera un estado nuevo, que FuenteDatosPizzeria publica en su StateFlow
// Los cálculos del resumen viven aquí (Model), así las vistas solo muestran los valores
data class EstadoPizzeria(
    val catalogo: List<Producto>,
    val pedidos: List<Pedido>,
    val clientes: List<Cliente>,
    val repartidores: List<Repartidor>,
    // Historial de interacciones en orden cronológico
    val actividades: List<EventoActividad> = emptyList(),
    // Número de la fotografía: distingue dos estados con las mismas listas (los pedidos cambian dentro del mismo objeto)
    val version: Long = 0L
) {
    // Datos del mensaje de resumen de la pantalla inicial
    val totalClientes: Int get() = clientes.size
    val totalPedidos: Int get() = pedidos.size

    // Registro conserva el orden de registro: el último de la lista es el más reciente
    val ultimoCliente: Cliente? get() = clientes.lastOrNull()

    // Polimorfismo: clientes y repartidores se listan juntos como Usuario
    val usuarios: List<Usuario> get() = clientes + repartidores

    // Totales del día: los pedidos rechazados y cancelados no suman al total vendido
    val pedidosEntregados: Int get() = pedidos.count { it.estado == EstadoPedido.ENTREGADO }
    val pedidosRechazados: Int get() = pedidos.count { it.estado == EstadoPedido.RECHAZADO }
    val pedidosCancelados: Int get() = pedidos.count { it.estado == EstadoPedido.CANCELADO }
    val pedidosEnCurso: Int get() = totalPedidos - pedidosEntregados - pedidosRechazados - pedidosCancelados
    val totalVendido: Long
        get() = pedidos.filter { it.estado != EstadoPedido.RECHAZADO && it.estado != EstadoPedido.CANCELADO }
            .sumOf { it.total }

    // Seguimiento de repartidores: pedido que el repartidor lleva en este momento (null si no lleva ninguno)
    fun pedidoEnCaminoDe(repartidor: Repartidor): Pedido? =
        pedidos.find { it.repartidor === repartidor && it.estado == EstadoPedido.EN_CAMINO }

    // Pedido abierto desde el enlace de confirmación (null si el id no existe)
    fun buscarPedido(idPedido: Long): Pedido? = pedidos.find { it.idPedido == idPedido }

    // Seguimiento: línea de tiempo de un pedido (cronológica)
    fun historialDePedido(idPedido: Long): List<EventoActividad> = actividades.filter { it.idPedido == idPedido }

    // Historial de un cliente: sus datos y todos sus pedidos (también eliminados), el más reciente primero
    fun historialDeCliente(idCliente: Int): List<EventoActividad> =
        actividades.filter { it.idCliente == idCliente }.asReversed()

    fun pedidosDeCliente(idCliente: Int): List<Pedido> = pedidos.filter { it.cliente.id == idCliente }

    // Últimas actividades de la jornada para la pantalla de inicio (la más reciente primero)
    fun actividadReciente(cantidad: Int = 5): List<EventoActividad> = actividades.takeLast(cantidad).asReversed()
}
