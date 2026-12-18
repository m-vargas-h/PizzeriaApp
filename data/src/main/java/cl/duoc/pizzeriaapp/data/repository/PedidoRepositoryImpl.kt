package cl.duoc.pizzeriaapp.data.repository

import cl.duoc.pizzeriaapp.data.FuenteDatosPizzeria
import cl.duoc.pizzeriaapp.model.EstadoPedido
import cl.duoc.pizzeriaapp.model.EventoActividad
import cl.duoc.pizzeriaapp.model.Pedido
import cl.duoc.pizzeriaapp.model.ResultadoOperacion
import cl.duoc.pizzeriaapp.model.SolicitudPedido
import cl.duoc.pizzeriaapp.model.TipoEntrega
import cl.duoc.pizzeriaapp.service.avanzarPedido
import cl.duoc.pizzeriaapp.service.procesarPedido
import java.time.LocalTime

// Cada operación que cambia un pedido queda en el historial de la jornada (registro detallado)
class PedidoRepositoryImpl(private val fuente: FuenteDatosPizzeria) : PedidoRepository {

    // Los mensajes de procesarPedido (inventario, notificaciones, despacho) se siguen viendo en Logcat
    override suspend fun crearPedido(solicitud: SolicitudPedido): Pedido =
        fuente.ejecutar(DEMORA_PEDIDO_MS) { jornada ->
            val pedido = Pedido(
                idPedido = jornada.proximoIdPedido(),
                cliente = solicitud.cliente,
                items = listOf(solicitud.aItem()),
                notas = solicitud.notas.ifBlank { null },
                tipoEntrega = solicitud.tipoEntrega,
                horaEntrega = solicitud.horaEntrega
            )
            jornada.agregarPedido(pedido)
            procesarPedido(pedido, jornada.inventario, jornada.repartidores, EstadoPedido.EN_PREPARACION)
            jornada.actividades.registrarCambiosPedido(pedido, null, null, fuente.responsable())
            pedido
        }

    override suspend fun obtenerPedidos(): List<Pedido> =
        fuente.ejecutar(0L) { it.pedidosDelDia().toList() }

    override suspend fun obtenerPedido(idPedido: Long): Pedido? =
        fuente.ejecutar(0L) { it.buscarPedido(idPedido) }

    override suspend fun avanzarEstado(idPedido: Long): Pedido? =
        fuente.ejecutar(DEMORA_ACTUALIZACION_MS) { jornada ->
            jornada.buscarPedido(idPedido)?.also { pedido ->
                val estadoAntes = pedido.estado
                val repartidorAntes = pedido.repartidor
                avanzarPedido(pedido, jornada.repartidores)
                jornada.actividades.registrarCambiosPedido(pedido, estadoAntes, repartidorAntes, fuente.responsable())
            }
        }

    override suspend fun cancelarPedido(idPedido: Long): Pedido? =
        fuente.ejecutar(DEMORA_ACTUALIZACION_MS) { jornada ->
            jornada.buscarPedido(idPedido)?.also { pedido ->
                val estadoAntes = pedido.estado
                pedido.cancelar()
                jornada.actividades.registrarCambiosPedido(pedido, estadoAntes, pedido.repartidor, fuente.responsable())
            }
        }

    // Si el pedido ya se entregó a mano desde el listado (o se canceló), el servicio no lo vuelve a entregar
    override suspend fun entregarPedido(idPedido: Long): Boolean =
        fuente.ejecutar(0L) { jornada ->
            val pedido = jornada.buscarPedido(idPedido)
            if (pedido == null || pedido.estado != EstadoPedido.EN_CAMINO) {
                false
            } else {
                val entregado = avanzarPedido(pedido, jornada.repartidores) == EstadoPedido.ENTREGADO
                // Lo hace EntregaService, no una persona
                jornada.actividades.registrarCambiosPedido(
                    pedido, EstadoPedido.EN_CAMINO, pedido.repartidor, EventoActividad.RESPONSABLE_SERVICIO
                )
                entregado
            }
        }

    override suspend fun actualizarEntrega(
        idPedido: Long,
        tipo: TipoEntrega,
        hora: LocalTime?,
        notas: String
    ): ResultadoOperacion =
        fuente.ejecutar(DEMORA_ACTUALIZACION_MS) { jornada ->
            val pedido = jornada.buscarPedido(idPedido) ?: return@ejecutar ResultadoOperacion.NO_ENCONTRADO
            pedido.actualizarEntrega(tipo, hora, notas).also { resultado ->
                if (resultado == ResultadoOperacion.EXITOSA) {
                    jornada.actividades.registrarEntregaEditada(pedido, fuente.responsable())
                }
            }
        }

    override suspend fun eliminarPedido(idPedido: Long): ResultadoOperacion =
        fuente.ejecutar(DEMORA_ACTUALIZACION_MS) { jornada ->
            // Se busca antes de eliminar: el evento conserva el detalle del pedido en el historial
            val pedido = jornada.buscarPedido(idPedido)
            jornada.eliminarPedido(idPedido).also { resultado ->
                if (resultado == ResultadoOperacion.EXITOSA && pedido != null) {
                    jornada.actividades.registrarPedidoEliminado(pedido, fuente.responsable())
                }
            }
        }

    companion object {
        private const val DEMORA_PEDIDO_MS = 1000L
        private const val DEMORA_ACTUALIZACION_MS = 600L
    }
}
