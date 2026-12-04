package cl.duoc.pizzeriaapp.ui.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.pizzeriaapp.data.EstadoPizzeria
import cl.duoc.pizzeriaapp.data.repository.ClienteRepository
import cl.duoc.pizzeriaapp.data.repository.PedidoRepository
import cl.duoc.pizzeriaapp.data.repository.ResumenRepository
import cl.duoc.pizzeriaapp.model.Cliente
import cl.duoc.pizzeriaapp.model.EstadoPedido
import cl.duoc.pizzeriaapp.model.Producto
import cl.duoc.pizzeriaapp.utils.CORREO_POR_DEFECTO
import cl.duoc.pizzeriaapp.utils.TELEFONO_POR_DEFECTO
import cl.duoc.pizzeriaapp.utils.formatearPesos
import kotlinx.coroutines.launch

// ViewModel: intermediario entre la lógica (repositorio en :data) y las pantallas Compose
// Sobrevive a cambios de configuración (rotación), así la jornada no se vuelve a procesar
class PizzeriaViewModel(
    private val resumenRepository: ResumenRepository,
    private val clienteRepository: ClienteRepository,
    private val pedidoRepository: PedidoRepository
) : ViewModel() {

    // MutableLiveData privado: solo el ViewModel publica cambios; la UI observa el LiveData de solo lectura
    private val _estado = MutableLiveData<EstadoPizzeria>()
    val estado: LiveData<EstadoPizzeria> = _estado

    // Mensaje de confirmación o error de la última operación (se muestra en un Snackbar)
    private val _mensaje = MutableLiveData<String?>()
    val mensaje: LiveData<String?> = _mensaje

    // Notificación de progreso: true mientras se espera una respuesta del módulo :data
    private val _cargando = MutableLiveData(false)
    val cargando: LiveData<Boolean> = _cargando

    // Texto que acompaña al indicador de progreso ("Cargando datos...", "Generando resumen...")
    private val _mensajeCarga = MutableLiveData<String?>()
    val mensajeCarga: LiveData<String?> = _mensajeCarga

    init {
        // viewModelScope: la corrutina se cancela sola si el ViewModel se destruye
        viewModelScope.launch {
            _estado.value = conProgreso(MENSAJE_CARGA_INICIAL) { resumenRepository.cargarDatosIniciales() }
        }
    }

    // Se llama al entrar a Inicio o Pedidos: recalcula resumen y totales con el estado actual de la jornada
    fun generarResumen() {
        // Si ya hay una operación en curso, su resultado trae el estado actualizado
        if (_cargando.value == true) return
        viewModelScope.launch {
            _estado.value = conProgreso(MENSAJE_RESUMEN) { resumenRepository.generarResumen() }
        }
    }

    fun registrarCliente(nombre: String, telefono: String, correo: String, direccion: String) {
        viewModelScope.launch {
            val clientesAntes = _estado.value?.totalClientes ?: 0
            val cliente = conProgreso(MENSAJE_REGISTRO) {
                clienteRepository.registrarCliente(nombre, telefono, correo, direccion)
            }
            val nuevoEstado = resumenRepository.estadoActual()
            // Publicar un estado nuevo actualiza el resumen y las listas en pantalla
            _estado.value = nuevoEstado

            _mensaje.value = if (nuevoEstado.totalClientes == clientesAntes) {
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
                _estado.value = resumenRepository.estadoActual()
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

    // Muestra el indicador de progreso con su mensaje mientras dura la operación y lo oculta al terminar
    // finally: el indicador se oculta aunque la operación lance una excepción (por ejemplo, cantidad inválida)
    private suspend fun <T> conProgreso(mensajeCarga: String, operacion: suspend () -> T): T {
        _mensajeCarga.value = mensajeCarga
        _cargando.value = true
        try {
            return operacion()
        } finally {
            // El mensaje no se borra: así el texto sigue visible durante la animación de salida del indicador
            _cargando.value = false
        }
    }

    companion object {
        // Mensajes personalizados de las notificaciones de progreso
        const val MENSAJE_CARGA_INICIAL = "Cargando datos..."
        const val MENSAJE_RESUMEN = "Generando resumen..."
        const val MENSAJE_REGISTRO = "Registrando cliente..."
        const val MENSAJE_PEDIDO = "Procesando pedido..."
    }
}
