package cl.duoc.pizzeriaapp.data.repository

import cl.duoc.pizzeriaapp.model.Cliente
import cl.duoc.pizzeriaapp.model.Pedido
import cl.duoc.pizzeriaapp.model.Producto
import cl.duoc.pizzeriaapp.model.ResultadoOperacion
import cl.duoc.pizzeriaapp.model.SolicitudPedido
import cl.duoc.pizzeriaapp.model.TipoEntrega
import java.time.LocalTime

// Contrato de creación, consulta y actualización de pedidos
interface PedidoRepository {

    // El pedido nuevo toma el siguiente correlativo; Inventario lo acepta (En preparación) o lo rechaza
    // Lanza IllegalArgumentException si la cantidad está fuera de rango, si el tamaño o los extras
    // no corresponden al producto o si se pide despacho para un cliente sin dirección
    suspend fun crearPedido(solicitud: SolicitudPedido): Pedido

    // Atajo para un pedido simple (pizza mediana sin extras, entrega por defecto del cliente)
    suspend fun crearPedido(cliente: Cliente, producto: Producto, cantidad: Int, notas: String): Pedido =
        crearPedido(SolicitudPedido(cliente, producto, cantidad, notas = notas))

    suspend fun obtenerPedidos(): List<Pedido>

    suspend fun obtenerPedido(idPedido: Long): Pedido?

    // Avanza el pedido una etapa; si no puede (sin repartidores disponibles) queda igual. null si no existe
    suspend fun avanzarEstado(idPedido: Long): Pedido?

    // Cancela el pedido si aún no sale a reparto; si no se puede, queda igual. null si no existe
    suspend fun cancelarPedido(idPedido: Long): Pedido?

    // Lo usa EntregaService: true solo si el pedido estaba en camino y quedó entregado
    suspend fun entregarPedido(idPedido: Long): Boolean

    // Cambia la preferencia de entrega y las notas (solo antes de salir a reparto)
    suspend fun actualizarEntrega(idPedido: Long, tipo: TipoEntrega, hora: LocalTime?, notas: String): ResultadoOperacion

    // Solo pedidos cancelados o rechazados
    suspend fun eliminarPedido(idPedido: Long): ResultadoOperacion
}
