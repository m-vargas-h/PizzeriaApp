package cl.duoc.pizzeriaapp.ui.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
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
import kotlinx.coroutines.launch

// ViewModel de los formularios de registro (Cliente y Pedido)
// Valida los campos, envía las operaciones al repositorio y traduce el resultado a un mensaje para la vista
class RegistroViewModel(
    private val clienteRepository: ClienteRepository,
    private val pedidoRepository: PedidoRepository
) : BaseViewModel() {

    // Mensaje de confirmación o error de la última operación (se muestra en un Snackbar)
    // Cada mensaje nuevo indica que los datos de la jornada cambiaron
    private val _mensaje = MutableLiveData<String?>()
    val mensaje: LiveData<String?> = _mensaje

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

    fun registrarCliente(nombre: String, telefono: String, correo: String, direccion: String) {
        viewModelScope.launch {
            val clientesAntes = clienteRepository.obtenerClientes().size
            val cliente = conProgreso(MENSAJE_REGISTRO) {
                clienteRepository.registrarCliente(nombre, telefono, correo, direccion)
            }
            val clientesDespues = clienteRepository.obtenerClientes().size

            _mensaje.value = if (clientesDespues == clientesAntes) {
                "${cliente.nombre} ya estaba registrado"
            } else {
                val avisos = listOfNotNull(
                    "teléfono".takeIf { cliente.telefono == TELEFONO_POR_DEFECTO },
                    "correo".takeIf { cliente.correo == CORREO_POR_DEFECTO }
                )
                "Cliente registrado: ${cliente.nombre}" +
                        if (avisos.isEmpty()) "" else " (sin ${avisos.joinToString(" ni ")} válido)"
            }
        }
    }

    fun crearPedido(cliente: Cliente, producto: Producto, cantidad: Int, notas: String) {
        viewModelScope.launch {
            _mensaje.value = try {
                val pedido = conProgreso(MENSAJE_PEDIDO) {
                    pedidoRepository.crearPedido(cliente, producto, cantidad, notas)
                }
                if (pedido.estado == EstadoPedido.RECHAZADO) {
                    "Pedido #${pedido.idPedido} rechazado por falta de ingredientes"
                } else {
                    "Pedido #${pedido.idPedido} de ${cliente.nombre}: ${pedido.estado.descripcion} (${formatearPesos(pedido.total)})"
                }
            } catch (e: IllegalArgumentException) {
                // Validaciones del modelo (por ejemplo, cantidad fuera de rango)
                e.message
            }
        }
    }

    // La UI avisa que ya mostró el mensaje, para no repetirlo al recomponer
    fun mensajeMostrado() {
        _mensaje.value = null
    }

    companion object {
        const val MENSAJE_REGISTRO = "Registrando cliente..."
        const val MENSAJE_PEDIDO = "Procesando pedido..."
    }
}
