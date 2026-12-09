package cl.duoc.pizzeriaapp.ui.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import cl.duoc.pizzeriaapp.data.EstadoPizzeria
import cl.duoc.pizzeriaapp.data.repository.ResumenRepository

// ViewModel de la pantalla de inicio: carga inicial y resumen de la jornada (totales, último cliente)
// El mismo estado alimenta las listas de Clientes y Pedidos
// Depende de la interfaz ResumenRepository, no de su implementación (DIP)
class MainViewModel(
    private val resumenRepository: ResumenRepository
) : BaseViewModel() {

    // MutableLiveData privado: solo el ViewModel publica cambios; la UI observa el LiveData de solo lectura
    private val _estado = MutableLiveData<EstadoPizzeria>()
    val estado: LiveData<EstadoPizzeria> = _estado

    init {
        ejecutar(MENSAJE_CARGA_INICIAL, ERROR_CARGA) {
            _estado.value = resumenRepository.cargarDatosIniciales()
        }
    }

    // Se llama al entrar a Inicio o Pedidos: recalcula el resumen con el estado actual de la jornada
    // Si la carga inicial falló, este mismo llamado vuelve a intentarla (la fuente carga al primer uso exitoso)
    // Si ya hay una operación en curso se ignora: su resultado trae el estado actualizado
    fun generarResumen() {
        ejecutar(MENSAJE_RESUMEN, ERROR_RESUMEN) {
            _estado.value = resumenRepository.generarResumen()
        }
    }

    // Refresco inmediato (sin demora) después de que RegistroViewModel registra un cliente o un pedido
    fun actualizarEstado() {
        _estado.value = resumenRepository.estadoActual()
    }

    // Llamado por ConnectivityReceiver al conectarse a Wi-Fi: recarga la jornada y avisa en el Snackbar
    // Si ya hay una operación en curso se ignora (su resultado trae el estado actualizado)
    fun sincronizarPedidos() {
        ejecutar(MENSAJE_SINCRONIZACION, ERROR_SINCRONIZACION) {
            val estado = resumenRepository.generarResumen()
            _estado.value = estado
            publicarMensaje("Wi-Fi conectado: ${estado.totalPedidos} pedidos sincronizados")
        }
    }

    companion object {
        const val MENSAJE_CARGA_INICIAL = "Cargando datos..."
        const val MENSAJE_RESUMEN = "Generando resumen..."
        const val ERROR_CARGA = "No se pudieron cargar los datos. Vuelve a Inicio desde el menú para reintentar."
        const val ERROR_RESUMEN = "No se pudo generar el resumen."
        const val MENSAJE_SINCRONIZACION = "Sincronizando pedidos..."
        const val ERROR_SINCRONIZACION = "No se pudieron sincronizar los pedidos."
    }
}
