package cl.duoc.pizzeriaapp.ui.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import cl.duoc.pizzeriaapp.data.repository.ClienteRepository
import cl.duoc.pizzeriaapp.data.repository.PedidoRepository
import cl.duoc.pizzeriaapp.model.Cliente
import cl.duoc.pizzeriaapp.model.EstadoPedido
import cl.duoc.pizzeriaapp.model.Producto
import cl.duoc.pizzeriaapp.utils.CORREO_POR_DEFECTO
import cl.duoc.pizzeriaapp.utils.TELEFONO_POR_DEFECTO
import cl.duoc.pizzeriaapp.utils.formatearPesos
import kotlinx.coroutines.launch

// ViewModel de los formularios de registro (Cliente y Pedido)
// Envía las operaciones al repositorio y traduce el resultado a un mensaje para la vista
class RegistroViewModel(
    private val clienteRepository: ClienteRepository,
    private val pedidoRepository: PedidoRepository
) : BaseViewModel() {

    // Mensaje de confirmación o error de la última operación (se muestra en un Snackbar)
    // Cada mensaje nuevo indica que los datos de la jornada cambiaron
    private val _mensaje = MutableLiveData<String?>()
    val mensaje: LiveData<String?> = _mensaje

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
