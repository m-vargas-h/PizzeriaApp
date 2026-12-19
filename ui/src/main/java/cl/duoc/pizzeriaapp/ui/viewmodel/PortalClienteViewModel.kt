package cl.duoc.pizzeriaapp.ui.viewmodel

import androidx.lifecycle.viewModelScope
import cl.duoc.pizzeriaapp.data.EstadoPizzeria
import cl.duoc.pizzeriaapp.data.repository.ResumenRepository
import cl.duoc.pizzeriaapp.model.Cliente
import cl.duoc.pizzeriaapp.model.EstadoPedido
import cl.duoc.pizzeriaapp.model.EventoActividad
import cl.duoc.pizzeriaapp.model.Pedido
import cl.duoc.pizzeriaapp.model.PeriodoPromocion
import cl.duoc.pizzeriaapp.model.Promocion
import cl.duoc.pizzeriaapp.model.TipoEntrega
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

// Lo que ve un cliente en su portal: solo sus datos, sus pedidos y las promociones
// cliente null: su registro ya no existe en la jornada (por ejemplo, el personal lo eliminó)
// version: la de la jornada; distingue dos estados con los mismos pedidos (que cambian por dentro)
data class DatosPortalCliente(
    val cliente: Cliente?,
    val enCurso: List<Pedido>,
    val anteriores: List<Pedido>,
    val historial: Map<Long, List<EventoActividad>>,
    val totalComprado: Long,
    val promocionVigente: Promocion?,
    val proximasPromociones: List<Promocion>,
    val version: Long
)

// Arma el portal a partir de la jornada (función pura, se prueba en la JVM)
// En curso: el más antiguo primero (el que llega antes) · Anteriores: el más reciente primero
fun armarPortalCliente(estado: EstadoPizzeria, idCliente: Int, hoy: LocalDate): DatosPortalCliente {
    val pedidos = estado.pedidosDeCliente(idCliente)
    val validos = pedidos.filter { it.estado != EstadoPedido.RECHAZADO && it.estado != EstadoPedido.CANCELADO }
    return DatosPortalCliente(
        cliente = estado.clientes.find { it.id == idCliente },
        enCurso = pedidos.filter { !it.estado.esFinal }.sortedBy { it.idPedido },
        anteriores = pedidos.filter { it.estado.esFinal }.sortedByDescending { it.idPedido },
        historial = pedidos.associate { it.idPedido to estado.historialDePedido(it.idPedido) },
        totalComprado = validos.sumOf { it.total },
        promocionVigente = PeriodoPromocion.vigente(hoy),
        proximasPromociones = PeriodoPromocion.proximas(hoy),
        version = estado.version
    )
}

// Avance del pedido para la barra de seguimiento (0 a 1) y el nombre de la etapa
// Un pedido para retiro no pasa por "En camino": Listo ya significa "Listo para retirar"
fun progresoPedido(pedido: Pedido): Float = when (pedido.estado) {
    EstadoPedido.PENDIENTE -> 0.1f
    EstadoPedido.EN_PREPARACION -> 0.35f
    EstadoPedido.LISTO -> if (pedido.tipoEntrega == TipoEntrega.RETIRO) 0.8f else 0.6f
    EstadoPedido.EN_CAMINO -> 0.85f
    EstadoPedido.ENTREGADO -> 1f
    EstadoPedido.RECHAZADO, EstadoPedido.CANCELADO -> 0f
}

fun etapaPedido(pedido: Pedido): String =
    if (pedido.estado == EstadoPedido.LISTO && pedido.tipoEntrega == TipoEntrega.RETIRO) "Listo para retirar"
    else pedido.estado.descripcion

// ViewModel del portal del cliente: misma jornada (StateFlow del repositorio), filtrada para un cliente
// El seguimiento es en vivo: cuando el personal o EntregaService cambian un pedido, el portal se actualiza solo
class PortalClienteViewModel(
    private val resumenRepository: ResumenRepository,
    private val idCliente: Int,
    private val hoy: () -> LocalDate = LocalDate::now
) : BaseViewModel() {

    // map + stateIn: transforma el estado de la jornada en los datos del portal
    val portal: StateFlow<DatosPortalCliente?> = resumenRepository.estado
        .map { estado -> estado?.let { armarPortalCliente(it, idCliente, hoy()) } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    // Error de la carga: sin datos, la pantalla ofrece "Reintentar" (null = sin error)
    private val _errorCarga = MutableStateFlow<String?>(null)
    val errorCarga: StateFlow<String?> = _errorCarga.asStateFlow()

    init {
        ejecutar(MainViewModel.MENSAJE_CARGA_INICIAL, ERROR_CARGA, alFallar = ::marcarError) {
            resumenRepository.cargarDatosIniciales()
        }
    }

    // Botón Actualizar y "Reintentar": también reintenta la carga si falló
    fun actualizar() {
        ejecutar(MENSAJE_ACTUALIZAR, ERROR_CARGA, alFallar = ::marcarError) {
            _errorCarga.value = null
            resumenRepository.generarResumen()
        }
    }

    private fun marcarError() {
        _errorCarga.value = ERROR_CARGA
    }

    companion object {
        const val MENSAJE_ACTUALIZAR = "Actualizando tus pedidos..."
        const val ERROR_CARGA = "No se pudieron cargar tus pedidos."
    }
}
