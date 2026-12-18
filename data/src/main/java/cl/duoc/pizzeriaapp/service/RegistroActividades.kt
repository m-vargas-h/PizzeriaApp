package cl.duoc.pizzeriaapp.service

import cl.duoc.pizzeriaapp.model.Cliente
import cl.duoc.pizzeriaapp.model.EstadoPedido
import cl.duoc.pizzeriaapp.model.EventoActividad
import cl.duoc.pizzeriaapp.model.Pedido
import cl.duoc.pizzeriaapp.model.Repartidor
import cl.duoc.pizzeriaapp.model.TipoEvento
import java.time.LocalDateTime

// Historial de interacciones de la jornada (registro de actividades)
// Solo se agregan eventos: un evento registrado no se modifica ni se borra (también los de pedidos eliminados)
// reloj inyectable: las pruebas fijan la hora de los eventos
class RegistroActividades(private val reloj: () -> LocalDateTime = LocalDateTime::now) {

    private val eventos = mutableListOf<EventoActividad>()
    private var siguienteId = 1L

    // Orden cronológico (el primero es el más antiguo)
    fun todos(): List<EventoActividad> = eventos.toList()

    fun registrar(
        tipo: TipoEvento,
        descripcion: String,
        responsable: String,
        idPedido: Long? = null,
        idCliente: Int? = null,
        estado: EstadoPedido? = null,
        fechaHora: LocalDateTime = reloj()
    ): EventoActividad =
        EventoActividad(siguienteId++, fechaHora, tipo, descripcion, responsable, idPedido, idCliente, estado)
            .also { eventos.add(it) }

    // Compara el pedido con su estado anterior y registra lo que cambió en la operación
    // estadoAntes null: el pedido se acaba de crear (se registra la creación y el resultado del inventario)
    fun registrarCambiosPedido(
        pedido: Pedido,
        estadoAntes: EstadoPedido?,
        repartidorAntes: Repartidor?,
        responsable: String,
        fechaHora: LocalDateTime = reloj()
    ) {
        if (estadoAntes == null) {
            registrarDePedido(
                pedido, TipoEvento.PEDIDO_CREADO,
                "Pedido #${pedido.idPedido} creado: ${pedido.detalleProductos()} (${pedido.descripcionEntrega()})",
                responsable, fechaHora
            )
        }
        val anterior = estadoAntes ?: EstadoPedido.PENDIENTE
        if (pedido.estado != anterior) {
            registrarDePedido(
                pedido, TipoEvento.CAMBIO_ESTADO,
                "Pedido #${pedido.idPedido}: ${anterior.descripcion} → ${pedido.estado.descripcion}",
                responsable, fechaHora
            )
        }
        val repartidor = pedido.repartidor
        if (repartidor != null && repartidor !== repartidorAntes) {
            registrarDePedido(
                pedido, TipoEvento.REPARTIDOR_ASIGNADO,
                "Pedido #${pedido.idPedido} asignado a ${repartidor.nombre}",
                responsable, fechaHora
            )
        }
    }

    fun registrarEntregaEditada(pedido: Pedido, responsable: String) =
        registrarDePedido(
            pedido, TipoEvento.ENTREGA_EDITADA,
            "Pedido #${pedido.idPedido}: entrega actualizada (${pedido.descripcionEntrega()})",
            responsable, reloj()
        )

    fun registrarPedidoEliminado(pedido: Pedido, responsable: String) =
        registrarDePedido(
            pedido, TipoEvento.PEDIDO_ELIMINADO,
            "Pedido #${pedido.idPedido} (${pedido.estado.descripcion}) eliminado del listado",
            responsable, reloj()
        )

    fun registrarCliente(tipo: TipoEvento, cliente: Cliente, responsable: String) =
        registrar(
            tipo = tipo,
            descripcion = "${tipo.descripcion}: ${cliente.nombre} (#${cliente.id})",
            responsable = responsable,
            idCliente = cliente.id
        )

    private fun registrarDePedido(
        pedido: Pedido,
        tipo: TipoEvento,
        descripcion: String,
        responsable: String,
        fechaHora: LocalDateTime
    ) = registrar(tipo, descripcion, responsable, pedido.idPedido, pedido.cliente.id, pedido.estado, fechaHora)
}
