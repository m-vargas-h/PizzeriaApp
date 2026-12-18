package cl.duoc.pizzeriaapp.ui.viewmodel

import cl.duoc.pizzeriaapp.data.repository.ClienteRepository
import cl.duoc.pizzeriaapp.data.repository.PedidoRepository
import cl.duoc.pizzeriaapp.model.Cliente
import cl.duoc.pizzeriaapp.model.EstadoPedido
import cl.duoc.pizzeriaapp.model.ItemPedido
import cl.duoc.pizzeriaapp.model.Pedido
import cl.duoc.pizzeriaapp.model.Producto
import cl.duoc.pizzeriaapp.utils.CORREO_POR_DEFECTO
import cl.duoc.pizzeriaapp.utils.TELEFONO_POR_DEFECTO
import cl.duoc.pizzeriaapp.utils.esCorreoValido
import cl.duoc.pizzeriaapp.utils.esTelefonoValido
import cl.duoc.pizzeriaapp.utils.formatearPesos
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// ViewModel de las operaciones que modifican la jornada: formularios de registro (Cliente y Pedido)
// y acciones del listado de pedidos (actualizar y cancelar)
// Valida los campos, envía las operaciones al repositorio y traduce el resultado a un mensaje para la vista
class RegistroViewModel(
    private val clienteRepository: ClienteRepository,
    private val pedidoRepository: PedidoRepository
) : BaseViewModel() {

    // Los cambios en la jornada llegan a las pantallas por el StateFlow del repositorio;
    // mensaje (heredado de BaseViewModel) solo informa el resultado en el Snackbar

    // Id del pedido que acaba de salir a reparto: la Activity inicia EntregaService con él
    private val _pedidoEnCamino = MutableStateFlow<Long?>(null)
    val pedidoEnCamino: StateFlow<Long?> = _pedidoEnCamino.asStateFlow()

    // Validación en vivo del formulario de cliente (funciones Regex del módulo :utils)
    // Teléfono y correo son opcionales: si quedan vacíos, Registro asigna los valores por defecto
    fun validarCliente(nombre: String, telefono: String, correo: String) = ValidacionCliente(
        errorNombre = if (nombre.isBlank()) "Obligatorio" else null,
        errorTelefono = if (telefono.isNotBlank() && !esTelefonoValido(telefono)) "Formato: +56 9 12345678" else null,
        errorCorreo = if (correo.isNotBlank() && !esCorreoValido(correo)) "Formato: nombre@dominio.cl" else null
    )

    // Validación del formulario de pedido: mismo rango de cantidad que valida ItemPedido en el modelo
    fun validarPedido(cliente: Cliente?, producto: Producto?, cantidadTexto: String): ValidacionPedido {
        val cantidad = cantidadTexto.toIntOrNull()?.takeIf { it in ItemPedido.RANGO_CANTIDAD }
        return ValidacionPedido(
            cantidad = cantidad,
            errorCantidad = if (cantidad == null) {
                "Entre ${ItemPedido.RANGO_CANTIDAD.first} y ${ItemPedido.RANGO_CANTIDAD.last}"
            } else null,
            faltaSeleccion = cliente == null || producto == null
        )
    }

    // ejecutar: ignora un segundo registro mientras el primero está en curso y captura errores inesperados
    // El mensaje se publica dentro de la operación, con el indicador de progreso aún visible
    fun registrarCliente(nombre: String, telefono: String, correo: String, direccion: String) {
        ejecutar(MENSAJE_REGISTRO, ERROR_REGISTRO) {
            val clientesAntes = clienteRepository.obtenerClientes().size
            val cliente = clienteRepository.registrarCliente(nombre, telefono, correo, direccion)
            val clientesDespues = clienteRepository.obtenerClientes().size

            publicarMensaje(
                if (clientesDespues == clientesAntes) {
                    "${cliente.nombre} ya estaba registrado"
                } else {
                    // Se conservan los avisos de teléfono y correo inválidos
                    val avisos = listOfNotNull(
                        "teléfono".takeIf { cliente.telefono == TELEFONO_POR_DEFECTO },
                        "correo".takeIf { cliente.correo == CORREO_POR_DEFECTO }
                    )
                    "Cliente registrado: ${cliente.nombre}" +
                            if (avisos.isEmpty()) "" else " (sin ${avisos.joinToString(" ni ")} válido)"
                }
            )
        }
    }

    fun crearPedido(cliente: Cliente, producto: Producto, cantidad: Int, notas: String) {
        ejecutar(MENSAJE_PEDIDO, ERROR_PEDIDO) {
            publicarMensaje(
                try {
                    val pedido = pedidoRepository.crearPedido(cliente, producto, cantidad, notas)
                    if (pedido.estado == EstadoPedido.RECHAZADO) {
                        "Pedido #${pedido.idPedido} rechazado por falta de ingredientes"
                    } else {
                        "Pedido #${pedido.idPedido} de ${cliente.nombre}: ${pedido.estado.descripcion} (${formatearPesos(pedido.total)})"
                    }
                } catch (e: IllegalArgumentException) {
                    // Error esperado del modelo (cantidad fuera de rango): se muestra su mensaje específico
                    e.message
                }
            )
        }
    }

    // Botón Actualizar del listado: avanza el pedido una etapa
    fun actualizarPedido(pedido: Pedido) {
        ejecutar(MENSAJE_ACTUALIZACION, ERROR_ACTUALIZACION) {
            val estadoAnterior = pedido.estado
            val actualizado = pedidoRepository.avanzarEstado(pedido.idPedido)
            if (actualizado?.estado == EstadoPedido.EN_CAMINO) _pedidoEnCamino.value = actualizado.idPedido
            publicarMensaje(
                when {
                    actualizado == null -> "No se encontró el pedido #${pedido.idPedido}"
                    actualizado.estado == estadoAnterior ->
                        "El pedido #${pedido.idPedido} sigue ${estadoAnterior.descripcion}: no hay repartidores disponibles"
                    else -> "Pedido #${pedido.idPedido}: ${actualizado.estado.descripcion}"
                }
            )
        }
    }

    // Botón Cancelar del listado (después de confirmar en el diálogo)
    fun cancelarPedido(pedido: Pedido) {
        ejecutar(MENSAJE_CANCELACION, ERROR_ACTUALIZACION) {
            val actualizado = pedidoRepository.cancelarPedido(pedido.idPedido)
            publicarMensaje(
                if (actualizado?.estado == EstadoPedido.CANCELADO) "Pedido #${pedido.idPedido} cancelado"
                else "El pedido #${pedido.idPedido} ya no se puede cancelar"
            )
        }
    }

    // La Activity avisa que ya inició el servicio, para no iniciarlo de nuevo al recomponer
    fun pedidoEnCaminoAtendido() {
        _pedidoEnCamino.value = null
    }

    companion object {
        const val MENSAJE_ACTUALIZACION = "Actualizando pedido..."
        const val MENSAJE_CANCELACION = "Cancelando pedido..."
        const val ERROR_ACTUALIZACION = "Error al actualizar el pedido."
        const val MENSAJE_REGISTRO = "Registrando cliente..."
        const val MENSAJE_PEDIDO = "Procesando pedido..."
        const val ERROR_REGISTRO = "Error al registrar el cliente."
        const val ERROR_PEDIDO = "Error al procesar el pedido."
    }
}
