package cl.duoc.pizzeriaapp.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import cl.duoc.pizzeriaapp.ui.components.PizzeriaTopBar
import cl.duoc.pizzeriaapp.ui.navigation.Pantalla
import cl.duoc.pizzeriaapp.ui.viewmodel.ConsultaViewModel
import cl.duoc.pizzeriaapp.ui.viewmodel.MainViewModel
import cl.duoc.pizzeriaapp.ui.viewmodel.RegistroViewModel

// Conexión entre los ViewModels y la interfaz: observa sus LiveData, muestra el Snackbar,
// arma el Scaffold con la barra superior y maneja la navegación entre pantallas
// MainViewModel -> Inicio (y listas de Clientes/Pedidos) · RegistroViewModel -> formularios · ConsultaViewModel -> Productos
@Composable
fun PizzeriaRoute(
    mainViewModel: MainViewModel,
    registroViewModel: RegistroViewModel,
    consultaViewModel: ConsultaViewModel,
    modifier: Modifier = Modifier
) {
    // observeAsState: cada vez que un LiveData publica un valor nuevo, la pantalla se recompone
    val estado by mainViewModel.estado.observeAsState()
    val productos by consultaViewModel.productos.observeAsState(emptyList())
    val mensaje by registroViewModel.mensaje.observeAsState()
    // Errores de la carga del resumen o del catálogo (los publica BaseViewModel.ejecutar)
    val errorMain by mainViewModel.mensaje.observeAsState()
    val errorConsulta by consultaViewModel.mensaje.observeAsState()

    // Notificación de progreso: se muestra si cualquiera de los ViewModels está esperando al módulo :data
    val cargandoMain by mainViewModel.cargando.observeAsState(false)
    val cargandoRegistro by registroViewModel.cargando.observeAsState(false)
    val cargandoConsulta by consultaViewModel.cargando.observeAsState(false)
    val mensajeMain by mainViewModel.mensajeCarga.observeAsState()
    val mensajeRegistro by registroViewModel.mensajeCarga.observeAsState()
    val mensajeConsulta by consultaViewModel.mensajeCarga.observeAsState()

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

    // Pantalla actual elegida en el menú; rememberSaveable la conserva al rotar
    var pantallaActual by rememberSaveable { mutableStateOf(Pantalla.INICIO) }

    // Navegación desde el menú: cada pantalla pide a su ViewModel los datos actualizados
    val navegarA: (Pantalla) -> Unit = { destino ->
        pantallaActual = destino
        when (destino) {
            Pantalla.INICIO, Pantalla.PEDIDOS -> mainViewModel.generarResumen()
            Pantalla.PRODUCTOS -> consultaViewModel.cargarCatalogo()
            Pantalla.CLIENTES -> Unit
        }
    }

    // Botón atrás del sistema: desde cualquier sección vuelve a Inicio antes de salir de la app
    BackHandler(enabled = pantallaActual != Pantalla.INICIO) {
        navegarA(Pantalla.INICIO)
    }

    // Resultado de un registro: se refresca el resumen y se muestra el mensaje
    LaunchedEffect(mensaje) {
        mensaje?.let {
            mainViewModel.actualizarEstado()
            snackbarHostState.showSnackbar(it)
            registroViewModel.mensajeMostrado()
        }
    }

    // Errores de MainViewModel y ConsultaViewModel: solo se informan en el Snackbar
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
        // Barra superior con el menú desplegable de navegación
        topBar = {
            PizzeriaTopBar(
                pantallaActual = pantallaActual,
                onNavegar = navegarA
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        // Los datos de los ViewModels llegan a las pantallas y las acciones de los formularios vuelven a RegistroViewModel
        PizzeriaScreen(
            estado = estado,
            productos = productos,
            pantalla = pantallaActual,
            modifier = Modifier.padding(innerPadding),
            cargando = cargando,
            mensajeCarga = mensajeCarga,
            onRegistrarCliente = registroViewModel::registrarCliente,
            onCrearPedido = registroViewModel::crearPedido,
            validarCliente = registroViewModel::validarCliente,
            validarPedido = registroViewModel::validarPedido
        )
    }
}
