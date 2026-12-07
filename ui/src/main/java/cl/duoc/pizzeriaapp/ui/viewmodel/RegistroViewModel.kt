package cl.duoc.pizzeriaapp.ui.viewmodel

import cl.duoc.pizzeriaapp.data.repository.ClienteRepository
import cl.duoc.pizzeriaapp.data.repository.PedidoRepository
import cl.duoc.pizzeriaapp.model.Cliente
import cl.duoc.pizzeriaapp.model.EstadoPedido
import cl.duoc.pizzeriaapp.model.ItemPedido
import cl.duoc.pizzeriaapp.model.Producto
import cl.duoc.pizzeriaapp.utils.CORREO_POR_DEFECTO
import cl.duoc.pizzeriaapp.utils.TELEFONO_POR_DEFECTO
import cl.duoc.pizzeriaapp.utils.esCorreoValido
import cl.duoc.pizzeriaapp.utils.esTelefonoValido
import cl.duoc.pizzeriaapp.utils.formatearPesos

// ViewModel de los formularios de registro (Cliente y Pedido)
// Valida los campos, envía las operaciones al repositorio y traduce el resultado a un mensaje para la vista
class RegistroViewModel(
    private val clienteRepository: ClienteRepository,
    private val pedidoRepository: PedidoRepository
) : BaseViewModel() {

    // mensaje (heredado de BaseViewModel): cada mensaje nuevo indica que los datos de la jornada cambiaron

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

    companion object {
        const val MENSAJE_REGISTRO = "Registrando cliente..."
        const val MENSAJE_PEDIDO = "Procesando pedido..."
        const val ERROR_REGISTRO = "Error al registrar el cliente."
        const val ERROR_PEDIDO = "Error al procesar el pedido."
    }
}
