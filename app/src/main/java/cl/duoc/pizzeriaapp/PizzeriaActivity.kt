package cl.duoc.pizzeriaapp

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import cl.duoc.pizzeriaapp.componentes.intents.CompartirPedido
import cl.duoc.pizzeriaapp.componentes.receivers.ConnectivityReceiver
import cl.duoc.pizzeriaapp.componentes.services.EntregaService
import cl.duoc.pizzeriaapp.componentes.providers.ExportadorPedidos
import cl.duoc.pizzeriaapp.componentes.receivers.PedidoActualizadoReceiver
import cl.duoc.pizzeriaapp.model.Rol
import cl.duoc.pizzeriaapp.ui.navigation.Pantalla
import cl.duoc.pizzeriaapp.ui.screens.PizzeriaRoute
import cl.duoc.pizzeriaapp.ui.theme.PizzeriaAppTheme
import cl.duoc.pizzeriaapp.ui.viewmodel.ConsultaViewModel
import cl.duoc.pizzeriaapp.ui.viewmodel.MainViewModel
import cl.duoc.pizzeriaapp.ui.viewmodel.PizzeriaViewModelFactory
import cl.duoc.pizzeriaapp.ui.viewmodel.RegistroViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Base de las Activities de la app: cada Activity concreta solo indica qué Pantalla muestra
// Crea los ViewModels con los repositorios de AppContainer (compartidos por todas las Activities)
// y resuelve la navegación entre Activities con intents explícitos
abstract class PizzeriaActivity : ComponentActivity() {

    protected abstract val pantalla: Pantalla

    // Solo ConfirmacionPedidoActivity lo sobrescribe (id que viene en el enlace externo)
    protected open val idPedidoSeleccionado: Long? = null

    private val container by lazy { (application as PizzeriaApplication).container }

    private val factory by lazy {
        PizzeriaViewModelFactory.crear(
            container.resumenRepository,
            container.clienteRepository,
            container.productoRepository,
            container.pedidoRepository
        )
    }

    // by viewModels(): el sistema crea cada ViewModel una vez por Activity y lo conserva al rotar la pantalla
    protected val mainViewModel: MainViewModel by viewModels { factory }
    protected val registroViewModel: RegistroViewModel by viewModels { factory }
    protected val consultaViewModel: ConsultaViewModel by viewModels { factory }

    // Broadcast Receivers registrados en tiempo de ejecución: escuchan solo mientras la Activity está visible
    private val connectivityReceiver = ConnectivityReceiver(onWifiConectado = { mainViewModel.sincronizarPedidos() })
    // La lista ya se actualiza por StateFlow: el receiver solo avisa al usuario que un pedido fue entregado
    private val pedidoActualizadoReceiver = PedidoActualizadoReceiver(onPedidoActualizado = { mainViewModel.avisarPedidoEntregado() })

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Pantallas del personal: sin sesión (por ejemplo, al abrir el enlace pizzeriaapp://pedido/{id}) se va al login
        // y un cliente va a su portal (por ejemplo, al tocar una notificación que abre Pedidos)
        // finish() en onCreate: el sistema no llama onStart/onStop, así que los receivers no se registran
        val sesion = container.authRepository.sesionActual()
        if (sesion == null) {
            irALogin()
            return
        }
        if (sesion.rol != Rol.PERSONAL) {
            irA(ClienteActivity::class.java)
            return
        }

        enableEdgeToEdge()

        setContent {
            PizzeriaAppTheme {
                PizzeriaRoute(
                    pantalla = pantalla,
                    mainViewModel = mainViewModel,
                    registroViewModel = registroViewModel,
                    consultaViewModel = consultaViewModel,
                    onNavegar = ::navegarA,
                    // Inicio es la Activity raíz: sin flecha atrás
                    onVolver = if (pantalla == Pantalla.INICIO) null else ::finish,
                    // Un pedido salió a reparto: se inicia el servicio que notifica al cliente
                    onPedidoEnCamino = { idPedido -> EntregaService.iniciar(this@PizzeriaActivity, idPedido) },
                    onExportarPedidos = ::exportarPedidos,
                    // Intent implícito: compartir los datos del pedido con otra app (correo, mensajería...)
                    onCompartirPedido = { pedido ->
                        abrirOtraApp(CompartirPedido.intent(pedido), "No hay una app disponible para compartir el pedido")
                    },
                    idPedidoSeleccionado = idPedidoSeleccionado,
                    onCerrarSesion = ::cerrarSesion
                )
            }
        }
    }

    // Los datos de la jornada llegan por StateFlow, así que al volver a esta Activity ya están al día
    // Solo si la carga inicial falló (estado null) se reintenta al volver
    override fun onRestart() {
        super.onRestart()
        if (mainViewModel.estado.value == null) mainViewModel.generarResumen()
    }

    // RECEIVER_NOT_EXPORTED: ninguna otra app puede enviarles broadcasts (los del sistema sí llegan)
    override fun onStart() {
        super.onStart()
        ContextCompat.registerReceiver(
            this, connectivityReceiver, ConnectivityReceiver.filtro(), ContextCompat.RECEIVER_NOT_EXPORTED
        )
        ContextCompat.registerReceiver(
            this, pedidoActualizadoReceiver, PedidoActualizadoReceiver.filtro(), ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }

    // Se desregistran al dejar de estar visible, para evitar fugas de memoria
    override fun onStop() {
        unregisterReceiver(connectivityReceiver)
        unregisterReceiver(pedidoActualizadoReceiver)
        super.onStop()
    }

    // Lee los pedidos desde PedidosProvider (fuera del hilo principal) y los comparte con un intent implícito
    // Si la lectura falla (por ejemplo, el provider no responde) se informa en el Snackbar sin cerrar la app
    private fun exportarPedidos() {
        lifecycleScope.launch {
            val csv = try {
                withContext(Dispatchers.IO) { ExportadorPedidos.leerComoCsv(contentResolver) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Error al leer los pedidos para exportar", e)
                mainViewModel.informar("No se pudieron leer los pedidos para exportarlos")
                return@launch
            }
            val envio = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "Pedidos del día - PizzeriaApp")
                putExtra(Intent.EXTRA_TEXT, csv)
            }
            // createChooser: el usuario elige la app (correo, mensajería, Drive...)
            abrirOtraApp(Intent.createChooser(envio, "Exportar pedidos"), "No hay una app disponible para exportar los pedidos")
        }
    }

    // Intent implícito: si ninguna app puede recibirlo (ActivityNotFoundException), se avisa en vez de cerrar la app
    private fun abrirOtraApp(intent: Intent, mensajeError: String) {
        try {
            startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Log.w(TAG, mensajeError, e)
            mainViewModel.informar(mensajeError)
        }
    }

    private fun cerrarSesion() {
        container.authRepository.cerrarSesion()
        irALogin()
    }

    private fun irALogin() = irA(LoginActivity::class.java)

    // NEW_TASK + CLEAR_TASK: se eliminan todas las Activities de la pila; con atrás no se vuelve a una pantalla protegida
    private fun irA(destino: Class<out Activity>) {
        startActivity(
            Intent(this, destino).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        )
        finish()
    }

    // Intent explícito: se indica la clase exacta de la Activity de destino
    private fun navegarA(destino: Pantalla) {
        if (destino == pantalla) return
        val intent = Intent(this, destino.claseActivity())
        if (destino == Pantalla.INICIO) {
            // Vuelve a la MainActivity existente en lugar de crear otra encima
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        startActivity(intent)
        // Entre Activities secundarias se reemplaza la actual: la pila queda Inicio -> pantalla elegida
        if (pantalla != Pantalla.INICIO) finish()
    }

    companion object {
        private const val TAG = "PizzeriaActivity"
    }
}

// Activity que muestra cada pantalla (el módulo :ui no conoce las Activities del módulo app)
private fun Pantalla.claseActivity(): Class<out Activity> = when (this) {
    Pantalla.INICIO -> MainActivity::class.java
    Pantalla.PEDIDOS -> PedidosActivity::class.java
    Pantalla.CLIENTES -> ClientesActivity::class.java
    Pantalla.REPARTIDORES -> RepartidoresActivity::class.java
    Pantalla.PRODUCTOS -> ProductosActivity::class.java
    Pantalla.CONFIRMACION -> ConfirmacionPedidoActivity::class.java
}
