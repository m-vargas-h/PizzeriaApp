package cl.duoc.pizzeriaapp.ui.viewmodel

import cl.duoc.pizzeriaapp.data.EstadoPizzeria
import cl.duoc.pizzeriaapp.data.repository.ResumenRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// ViewModel de la pantalla de inicio: carga inicial y resumen de la jornada (totales, último cliente)
// El mismo estado alimenta las listas de Clientes, Pedidos y Repartidores
// Depende de la interfaz ResumenRepository, no de su implementación (DIP)
class MainViewModel(
    private val resumenRepository: ResumenRepository
) : BaseViewModel() {

    // StateFlow del repositorio: cuando RegistroViewModel o EntregaService cambian la jornada,
    // el estado nuevo llega aquí solo (ya no hace falta pedir un refresco después de cada operación)
    val estado: StateFlow<EstadoPizzeria?> = resumenRepository.estado

    // Búsqueda, filtros y orden de los listados de Pedidos y Clientes
    // En el ViewModel: se conservan al rotar la pantalla (la vista aplica filtrarPedidos / filtrarUsuarios)
    private val _filtroPedidos = MutableStateFlow(FiltroPedidos())
    val filtroPedidos: StateFlow<FiltroPedidos> = _filtroPedidos.asStateFlow()

    private val _filtroUsuarios = MutableStateFlow(FiltroUsuarios())
    val filtroUsuarios: StateFlow<FiltroUsuarios> = _filtroUsuarios.asStateFlow()

    fun cambiarFiltroPedidos(filtro: FiltroPedidos) {
        _filtroPedidos.value = filtro
    }

    fun cambiarFiltroUsuarios(filtro: FiltroUsuarios) {
        _filtroUsuarios.value = filtro
    }

    // Error de la carga inicial: sin datos que mostrar, la pantalla ofrece "Reintentar" (null = sin error)
    private val _errorCarga = MutableStateFlow<String?>(null)
    val errorCarga: StateFlow<String?> = _errorCarga.asStateFlow()

    init {
        cargarDatos()
    }

    // Carga inicial; también la usa el botón "Reintentar" de la pantalla de error
    fun cargarDatos() {
        ejecutar(MENSAJE_CARGA_INICIAL, ERROR_CARGA, alFallar = { _errorCarga.value = ERROR_CARGA }) {
            _errorCarga.value = null
            resumenRepository.cargarDatosIniciales()
        }
    }

    // Recalcula el resumen con indicador de progreso
    // Si la carga inicial falló, este mismo llamado vuelve a intentarla (la fuente carga al primer uso exitoso)
    // Si ya hay una operación en curso se ignora: su resultado trae el estado actualizado
    fun generarResumen() {
        ejecutar(MENSAJE_RESUMEN, ERROR_RESUMEN) {
            resumenRepository.generarResumen()
            _errorCarga.value = null
        }
    }

    // Llamado por ConnectivityReceiver al conectarse a Wi-Fi: recarga la jornada y avisa en el Snackbar
    // Si ya hay una operación en curso se ignora (su resultado trae el estado actualizado)
    fun sincronizarPedidos() {
        ejecutar(MENSAJE_SINCRONIZACION, ERROR_SINCRONIZACION) {
            val estado = resumenRepository.generarResumen()
            publicarMensaje("Wi-Fi conectado: ${estado.totalPedidos} pedidos sincronizados")
        }
    }

    // Llamado por PedidoActualizadoReceiver cuando EntregaService entrega un pedido
    // La lista ya se actualizó por el StateFlow; aquí solo se avisa al usuario en el Snackbar
    fun avisarPedidoEntregado() {
        publicarMensaje(MENSAJE_PEDIDO_ENTREGADO)
    }

    // Errores que ocurren fuera de los ViewModels (por ejemplo, la Activity no encuentra una app para compartir)
    fun informar(texto: String) {
        publicarMensaje(texto)
    }

    companion object {
        const val MENSAJE_CARGA_INICIAL = "Cargando datos..."
        const val MENSAJE_RESUMEN = "Generando resumen..."
        const val ERROR_CARGA = "No se pudieron cargar los datos de la jornada."
        const val ERROR_RESUMEN = "No se pudo generar el resumen."
        const val MENSAJE_SINCRONIZACION = "Sincronizando pedidos..."
        const val ERROR_SINCRONIZACION = "No se pudieron sincronizar los pedidos."
        const val MENSAJE_PEDIDO_ENTREGADO = "Un pedido fue entregado al cliente"
    }
}
