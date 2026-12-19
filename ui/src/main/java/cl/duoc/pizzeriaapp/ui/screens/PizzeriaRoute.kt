package cl.duoc.pizzeriaapp.ui.screens

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import cl.duoc.pizzeriaapp.model.Pedido
import cl.duoc.pizzeriaapp.ui.components.comunes.PizzeriaTopBar
import cl.duoc.pizzeriaapp.ui.navigation.Pantalla
import cl.duoc.pizzeriaapp.ui.viewmodel.ConsultaViewModel
import cl.duoc.pizzeriaapp.ui.viewmodel.MainViewModel
import cl.duoc.pizzeriaapp.ui.viewmodel.RegistroViewModel

// Conexión entre los ViewModels y la interfaz de una Activity: observa sus StateFlow, muestra el Snackbar
// y arma el Scaffold con la barra superior
// pantalla: la que muestra esta Activity · onNavegar: la Activity abre otra con un intent explícito
// onVolver: null en la Activity principal; en las secundarias cierra la Activity (finish)
// MainViewModel -> Inicio, Repartidores y listas de Clientes/Pedidos · RegistroViewModel -> formularios · ConsultaViewModel -> Productos
@Composable
fun PizzeriaRoute(
    pantalla: Pantalla,
    mainViewModel: MainViewModel,
    registroViewModel: RegistroViewModel,
    consultaViewModel: ConsultaViewModel,
    onNavegar: (Pantalla) -> Unit,
    modifier: Modifier = Modifier,
    onVolver: (() -> Unit)? = null,
    // La Activity inicia EntregaService cuando un pedido sale a reparto
    onPedidoEnCamino: (Long) -> Unit = {},
    // La Activity lee los pedidos desde PedidosProvider y los comparte con otra app
    onExportarPedidos: () -> Unit = {},
    // La Activity comparte un pedido con otra app (intent implícito)
    onCompartirPedido: (Pedido) -> Unit = {},
    idPedidoSeleccionado: Long? = null,
    // La Activity borra la sesión y vuelve a LoginActivity
    onCerrarSesion: (() -> Unit)? = null
) {
    // collectAsState: cada vez que un StateFlow publica un valor nuevo, la pantalla se recompone
    // estado viene del StateFlow de la jornada: registrar, actualizar o entregar un pedido lo refresca solo
    val estado by mainViewModel.estado.collectAsState()
    val productos by consultaViewModel.productos.collectAsState()
    // Filtros de los listados: se guardan en los ViewModels, así se conservan al rotar
    val filtroPedidos by mainViewModel.filtroPedidos.collectAsState()
    val filtroUsuarios by mainViewModel.filtroUsuarios.collectAsState()
    val filtroProductos by consultaViewModel.filtro.collectAsState()
    val errorCarga by mainViewModel.errorCarga.collectAsState()
    val mensaje by registroViewModel.mensaje.collectAsState()
    val pedidoEnCamino by registroViewModel.pedidoEnCamino.collectAsState()
    // Errores de la carga del resumen o del catálogo y avisos de MainViewModel (los publica BaseViewModel)
    val errorMain by mainViewModel.mensaje.collectAsState()
    val errorConsulta by consultaViewModel.mensaje.collectAsState()

    // Notificación de progreso: se muestra si cualquiera de los ViewModels está esperando al módulo :data
    val cargandoMain by mainViewModel.cargando.collectAsState()
    val cargandoRegistro by registroViewModel.cargando.collectAsState()
    val cargandoConsulta by consultaViewModel.cargando.collectAsState()
    val mensajeMain by mainViewModel.mensajeCarga.collectAsState()
    val mensajeRegistro by registroViewModel.mensajeCarga.collectAsState()
    val mensajeConsulta by consultaViewModel.mensajeCarga.collectAsState()

    val cargando = cargandoMain || cargandoRegistro || cargandoConsulta
    val mensajeActivo = when {
        cargandoRegistro -> mensajeRegistro
        cargandoConsulta -> mensajeConsulta
        cargandoMain -> mensajeMain
        else -> null
    }
    // Conserva el último mensaje para que siga visible durante la animación de salida del indicador
    var mensajeCarga by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(mensajeActivo) { mensajeActivo?.let { mensajeCarga = it } }

    val snackbarHostState = remember { SnackbarHostState() }

    // Resultado de un registro: solo se muestra el mensaje (los datos ya llegaron por el StateFlow)
    LaunchedEffect(mensaje) {
        mensaje?.let {
            snackbarHostState.showSnackbar(it)
            registroViewModel.mensajeMostrado()
        }
    }

    // Pedido que salió a reparto: se entrega su id a la Activity (una sola vez) para iniciar el servicio
    LaunchedEffect(pedidoEnCamino) {
        pedidoEnCamino?.let {
            onPedidoEnCamino(it)
            registroViewModel.pedidoEnCaminoAtendido()
        }
    }

    // Mensajes de MainViewModel (errores, sincronización por Wi-Fi y pedido entregado) y errores de ConsultaViewModel: se informan en el Snackbar
    LaunchedEffect(errorMain) {
        errorMain?.let {
            snackbarHostState.showSnackbar(it)
            mainViewModel.mensajeMostrado()
        }
    }
    LaunchedEffect(errorConsulta) {
        errorConsulta?.let {
            snackbarHostState.showSnackbar(it)
            consultaViewModel.mensajeMostrado()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        // Barra superior con el menú desplegable de navegación (y flecha atrás en las Activities secundarias)
        topBar = {
            PizzeriaTopBar(
                pantallaActual = pantalla,
                onNavegar = onNavegar,
                onVolver = onVolver,
                onCerrarSesion = onCerrarSesion
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        // Los datos de los ViewModels llegan a las pantallas y las acciones de los formularios vuelven a RegistroViewModel
        PizzeriaScreen(
            estado = estado,
            productos = productos,
            pantalla = pantalla,
            modifier = Modifier.padding(innerPadding),
            cargando = cargando,
            mensajeCarga = mensajeCarga,
            errorCarga = errorCarga,
            onReintentarCarga = mainViewModel::cargarDatos,
            onGuardarCliente = registroViewModel::guardarCliente,
            onEliminarCliente = registroViewModel::eliminarCliente,
            onCrearPedido = registroViewModel::crearPedido,
            validarCliente = registroViewModel::validarCliente,
            validarPedido = registroViewModel::validarPedido,
            validarEntrega = registroViewModel::validarEntrega,
            onNavegar = onNavegar,
            onActualizarPedido = registroViewModel::actualizarPedido,
            onCancelarPedido = registroViewModel::cancelarPedido,
            onActualizarEntrega = registroViewModel::actualizarEntrega,
            onEliminarPedido = registroViewModel::eliminarPedido,
            onExportarPedidos = onExportarPedidos,
            onCompartirPedido = onCompartirPedido,
            idPedidoSeleccionado = idPedidoSeleccionado,
            filtroPedidos = filtroPedidos,
            onCambiarFiltroPedidos = mainViewModel::cambiarFiltroPedidos,
            filtroUsuarios = filtroUsuarios,
            onCambiarFiltroUsuarios = mainViewModel::cambiarFiltroUsuarios,
            filtroProductos = filtroProductos,
            onCambiarFiltroProductos = consultaViewModel::cambiarFiltro
        )
    }
}
