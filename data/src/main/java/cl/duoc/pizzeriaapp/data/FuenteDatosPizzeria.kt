package cl.duoc.pizzeriaapp.data

import cl.duoc.pizzeriaapp.app.Jornada
import cl.duoc.pizzeriaapp.model.EstadoPedido
import cl.duoc.pizzeriaapp.model.EventoActividad
import cl.duoc.pizzeriaapp.service.procesarPedido
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.LocalTime

// Fuente de datos local: la jornada en memoria que comparten todos los repositorios
// Una sola instancia (la crea AppContainer) asegura que clientes, productos y pedidos vean los mismos datos
// Responsabilidad única: ejecutar operaciones sobre la jornada fuera del hilo principal y de a una,
// y publicar el estado resultante
// dispatcher inyectable: la app usa Dispatchers.Default; las pruebas usan un dispatcher de prueba (sin esperas reales)
// responsable: nombre de quien hace la operación (el usuario con sesión iniciada), para el historial
class FuenteDatosPizzeria(
    private val jornada: Jornada = Jornada(),
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    val responsable: () -> String = { EventoActividad.RESPONSABLE_SISTEMA }
) {

    private var datosCargados = false

    // Mutex: si llegan dos operaciones seguidas, se ejecutan de a una sobre la misma jornada
    private val mutex = Mutex()

    // StateFlow (retroalimentación semana 8): fotografía de la jornada después de cada operación
    // null hasta la primera carga. Cualquier ViewModel o pantalla que lo observe recibe los cambios
    // hechos por otro ViewModel o por EntregaService, sin refrescos manuales
    private val _estado = MutableStateFlow<EstadoPizzeria?>(null)
    val estado: StateFlow<EstadoPizzeria?> = _estado.asStateFlow()

    // Versión de la fotografía: los pedidos cambian de estado dentro del mismo objeto, así que
    // dos fotografías seguidas podrían ser iguales; la versión asegura que StateFlow publique cada cambio
    private var version = 0L

    // suspend + dispatcher (Default en la app): la operación corre fuera del hilo principal
    // delay: simula el tiempo de respuesta de una fuente real (red o base de datos)
    // La primera operación carga los escenarios iniciales, sin importar qué repositorio la pida
    // Al terminar se publica el estado nuevo (si la operación lanza una excepción, no se publica)
    suspend fun <T> ejecutar(demoraMs: Long, operacion: (Jornada) -> T): T =
        withContext(dispatcher) {
            mutex.withLock {
                if (!datosCargados) {
                    cargarEscenariosIniciales()
                    datosCargados = true
                }
                delay(demoraMs)
                operacion(jornada).also { publicarEstado() }
            }
        }

    private fun publicarEstado() {
        _estado.value = EstadoPizzeria(
            catalogo = jornada.registro.obtenerCatalogo(),
            pedidos = jornada.pedidosDelDia().toList(),
            clientes = jornada.registro.obtenerClientes(),
            repartidores = jornada.repartidores,
            actividades = jornada.actividades.todos(),
            version = ++version
        )
    }

    private fun cargarEscenariosIniciales() {
        val clientes = registrarClientesIniciales(jornada.registro)
        crearPedidosIniciales(clientes, jornada.menu).zip(ESTADOS_OBJETIVO).forEach { (pedido, objetivo) ->
            jornada.agregarPedido(pedido)
            procesarPedido(pedido, jornada.inventario, jornada.repartidores, objetivo)
            // Historial de los pedidos precargados, con la fecha del pedido
            jornada.actividades.registrarCambiosPedido(
                pedido, null, null, EventoActividad.RESPONSABLE_DATOS_INICIALES, pedido.fecha.atTime(HORA_PEDIDOS_INICIALES)
            )
        }
    }

    companion object {
        private val HORA_PEDIDOS_INICIALES = LocalTime.of(12, 0)

        // Estado hasta el que se lleva cada pedido precargado (#1001 a #1004)
        private val ESTADOS_OBJETIVO = listOf(
            EstadoPedido.ENTREGADO,
            EstadoPedido.EN_CAMINO,
            EstadoPedido.LISTO,
            EstadoPedido.ENTREGADO      // sin champiñones suficientes: queda rechazado
        )
    }
}
