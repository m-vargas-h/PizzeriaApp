package cl.duoc.pizzeriaapp.data

import cl.duoc.pizzeriaapp.app.Jornada
import cl.duoc.pizzeriaapp.model.EstadoPedido
import cl.duoc.pizzeriaapp.service.procesarPedido
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

// Fuente de datos local: la jornada en memoria que comparten todos los repositorios
// Una sola instancia (la crea AppContainer) asegura que clientes, productos y pedidos vean los mismos datos
// Responsabilidad única: ejecutar operaciones sobre la jornada fuera del hilo principal y de a una
// dispatcher inyectable: la app usa Dispatchers.Default; las pruebas usan un dispatcher de prueba (sin esperas reales)
class FuenteDatosPizzeria(
    private val jornada: Jornada = Jornada(),
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default
) {

    private var datosCargados = false

    // Mutex: si llegan dos operaciones seguidas, se ejecutan de a una sobre la misma jornada
    private val mutex = Mutex()

    // suspend + dispatcher (Default en la app): la operación corre fuera del hilo principal
    // delay: simula el tiempo de respuesta de una fuente real (red o base de datos)
    // La primera operación carga los escenarios iniciales, sin importar qué repositorio la pida
    suspend fun <T> ejecutar(demoraMs: Long, operacion: (Jornada) -> T): T =
        withContext(dispatcher) {
            mutex.withLock {
                if (!datosCargados) {
                    cargarEscenariosIniciales()
                    datosCargados = true
                }
                delay(demoraMs)
                operacion(jornada)
            }
        }

    // Lectura inmediata del estado actual (sin demora), usada justo después de una operación
    fun <T> leer(operacion: (Jornada) -> T): T = operacion(jornada)

    private fun cargarEscenariosIniciales() {
        val clientes = registrarClientesIniciales(jornada.registro)
        crearPedidosIniciales(clientes, jornada.menu).zip(ESTADOS_OBJETIVO).forEach { (pedido, objetivo) ->
            jornada.agregarPedido(pedido)
            procesarPedido(pedido, jornada.inventario, jornada.repartidores, objetivo)
        }
    }

    companion object {
        // Estado hasta el que se lleva cada pedido precargado (#1001 a #1004)
        private val ESTADOS_OBJETIVO = listOf(
            EstadoPedido.ENTREGADO,
            EstadoPedido.EN_CAMINO,
            EstadoPedido.LISTO,
            EstadoPedido.ENTREGADO      // sin champiñones suficientes: queda rechazado
        )
    }
}
