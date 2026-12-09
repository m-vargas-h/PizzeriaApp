package cl.duoc.pizzeriaapp.data.repository

import cl.duoc.pizzeriaapp.model.Cliente
import cl.duoc.pizzeriaapp.model.Pedido
import cl.duoc.pizzeriaapp.model.Producto

// Contrato de creación, consulta y actualización de pedidos
interface PedidoRepository {

    // El pedido nuevo toma el siguiente correlativo; Inventario lo acepta (En preparación) o lo rechaza
    // Lanza IllegalArgumentException si la cantidad está fuera de rango
    suspend fun crearPedido(cliente: Cliente, producto: Producto, cantidad: Int, notas: String): Pedido

    suspend fun obtenerPedidos(): List<Pedido>

    suspend fun obtenerPedido(idPedido: Long): Pedido?

    // Avanza el pedido una etapa; si no puede (sin repartidores disponibles) queda igual. null si no existe
    suspend fun avanzarEstado(idPedido: Long): Pedido?

    // Cancela el pedido si aún no sale a reparto; si no se puede, queda igual. null si no existe
    suspend fun cancelarPedido(idPedido: Long): Pedido?

    // Lo usa EntregaService: true solo si el pedido estaba en camino y quedó entregado
    suspend fun entregarPedido(idPedido: Long): Boolean
}
