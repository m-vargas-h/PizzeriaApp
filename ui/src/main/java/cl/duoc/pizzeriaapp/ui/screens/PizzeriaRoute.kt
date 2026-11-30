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
import cl.duoc.pizzeriaapp.ui.viewmodel.PizzeriaViewModel

// Conexión entre el ViewModel y la interfaz: concentra la gestión de estados visuales del módulo :ui
// (observación de LiveData, Snackbar, Scaffold con la barra superior y navegación entre pantallas),
// así MainActivity queda solo como punto de entrada de la aplicación
@Composable
fun PizzeriaRoute(
    viewModel: PizzeriaViewModel,
    modifier: Modifier = Modifier
) {
    // observeAsState: cada vez que el LiveData publica un valor nuevo, la pantalla se recompone
    val estado by viewModel.estado.observeAsState()
    val mensaje by viewModel.mensaje.observeAsState()
    val cargando by viewModel.cargando.observeAsState(false)
    val mensajeCarga by viewModel.mensajeCarga.observeAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    // Pantalla actual elegida en el menú; rememberSaveable la conserva al rotar
    var pantallaActual by rememberSaveable { mutableStateOf(Pantalla.INICIO) }

    // Navegación desde el menú: Inicio y Pedidos muestran totales, así que se regenera el resumen
    val navegarA: (Pantalla) -> Unit = { destino ->
        pantallaActual = destino
        if (destino == Pantalla.INICIO || destino == Pantalla.PEDIDOS) {
            viewModel.generarResumen()
        }
    }

    // Botón atrás del sistema: desde cualquier sección vuelve a Inicio antes de salir de la app
    BackHandler(enabled = pantallaActual != Pantalla.INICIO) {
        navegarA(Pantalla.INICIO)
    }

    // Muestra el resultado de cada operación (cliente registrado, pedido creado o rechazado)
    LaunchedEffect(mensaje) {
        mensaje?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.mensajeMostrado()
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
        // Los datos del ViewModel llegan a las pantallas y las acciones de los formularios vuelven al ViewModel
        PizzeriaScreen(
            estado = estado,
            pantalla = pantallaActual,
            modifier = Modifier.padding(innerPadding),
            cargando = cargando,
            mensajeCarga = mensajeCarga,
            onRegistrarCliente = viewModel::registrarCliente,
            onCrearPedido = viewModel::crearPedido
        )
    }
}
