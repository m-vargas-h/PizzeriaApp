package cl.duoc.pizzeriaapp.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.duoc.pizzeriaapp.model.EstadoPedido
import cl.duoc.pizzeriaapp.model.EventoActividad
import cl.duoc.pizzeriaapp.model.Pedido
import cl.duoc.pizzeriaapp.ui.components.animaciones.FadeVisible
import cl.duoc.pizzeriaapp.ui.components.comunes.TituloSeccion
import cl.duoc.pizzeriaapp.ui.components.progreso.BarraProgreso
import cl.duoc.pizzeriaapp.ui.components.progreso.CargaPantallaCompleta
import cl.duoc.pizzeriaapp.ui.components.progreso.ErrorCarga
import cl.duoc.pizzeriaapp.ui.components.tarjetas.BannerPromocion
import cl.duoc.pizzeriaapp.ui.components.tarjetas.LineaTiempo
import cl.duoc.pizzeriaapp.ui.viewmodel.DatosPortalCliente
import cl.duoc.pizzeriaapp.ui.viewmodel.MainViewModel
import cl.duoc.pizzeriaapp.ui.viewmodel.PortalClienteViewModel
import cl.duoc.pizzeriaapp.ui.viewmodel.etapaPedido
import cl.duoc.pizzeriaapp.ui.viewmodel.progresoPedido
import cl.duoc.pizzeriaapp.utils.formatearFecha
import cl.duoc.pizzeriaapp.utils.formatearPesos

private val ANCHO_MAXIMO_PORTAL = 720.dp
private const val DURACION_PROGRESO = 800

// Etiquetas para las pruebas instrumentadas
fun tagPedidoCliente(idPedido: Long) = "portal_pedido_$idPedido"

// Conecta PortalClienteViewModel con la pantalla: StateFlow -> estado de Compose y mensajes en el Snackbar
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PortalClienteRoute(viewModel: PortalClienteViewModel, onCerrarSesion: () -> Unit) {
    val portal by viewModel.portal.collectAsState()
    val cargando by viewModel.cargando.collectAsState()
    val mensajeCarga by viewModel.mensajeCarga.collectAsState()
    val mensaje by viewModel.mensaje.collectAsState()
    val errorCarga by viewModel.errorCarga.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(mensaje) {
        mensaje?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.mensajeMostrado()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Mis pedidos") },
                actions = {
                    IconButton(onClick = viewModel::actualizar, enabled = !cargando) {
                        Icon(imageVector = Icons.Filled.Refresh, contentDescription = "Actualizar")
                    }
                    IconButton(onClick = onCerrarSesion) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Cerrar sesión")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            FadeVisible(visible = cargando && portal != null) { BarraProgreso(mensaje = mensajeCarga.orEmpty()) }
            val datos = portal
            val error = errorCarga
            when {
                datos == null && error != null && !cargando -> ErrorCarga(mensaje = error, onReintentar = viewModel::actualizar)
                datos == null -> CargaPantallaCompleta(mensaje = mensajeCarga ?: MainViewModel.MENSAJE_CARGA_INICIAL)
                else -> PortalClienteScreen(datos)
            }
        }
    }
}

// Portal del cliente: saludo, promociones, pedidos en curso con seguimiento en vivo e historial de pedidos
// El cliente solo ve su información: no tiene acceso a las pantallas del personal
@Composable
fun PortalClienteScreen(portal: DatosPortalCliente, modifier: Modifier = Modifier) {
    val cliente = portal.cliente
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = ANCHO_MAXIMO_PORTAL).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (cliente == null) {
                item {
                    Text(
                        text = "Tu registro de cliente ya no está disponible. Comunícate con la pizzería.",
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
                return@LazyColumn
            }
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(text = "Hola, ${cliente.nombre}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(text = "Pedidos: ${portal.enCurso.size + portal.anteriores.size} · Total comprado: ${formatearPesos(portal.totalComprado)}")
                        if (cliente.preferencias.isNotBlank()) {
                            Text(text = "Tus preferencias: ${cliente.preferencias}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            // Promoción vigente (o la próxima) del calendario de promociones
            item { BannerPromocion() }

            item { TituloSeccion("Pedidos en curso") }
            if (portal.enCurso.isEmpty()) {
                item { Text("No tienes pedidos en curso.", style = MaterialTheme.typography.bodyMedium) }
            }
            items(portal.enCurso, key = { it.idPedido }, contentType = { "pedido" }) { pedido ->
                TarjetaPedidoCliente(
                    pedido = pedido,
                    estadoPedido = pedido.estado,
                    etapa = etapaPedido(pedido),
                    progreso = progresoPedido(pedido),
                    entrega = pedido.descripcionEntrega(),
                    repartidor = pedido.repartidor?.nombre,
                    historial = portal.historial[pedido.idPedido].orEmpty(),
                    modifier = Modifier.animateItem()
                )
            }

            item { TituloSeccion("Historial de pedidos") }
            if (portal.anteriores.isEmpty()) {
                item { Text("Aún no tienes pedidos finalizados.", style = MaterialTheme.typography.bodyMedium) }
            }
            items(portal.anteriores, key = { it.idPedido }, contentType = { "pedido" }) { pedido ->
                TarjetaPedidoCliente(
                    pedido = pedido,
                    estadoPedido = pedido.estado,
                    etapa = etapaPedido(pedido),
                    progreso = null,
                    entrega = pedido.descripcionEntrega(),
                    repartidor = pedido.repartidor?.nombre,
                    historial = portal.historial[pedido.idPedido].orEmpty(),
                    modifier = Modifier.animateItem()
                )
            }
        }
    }
}

// Pedido del cliente: etapa, barra de seguimiento animada (solo en curso), detalle y su línea de tiempo
// Los datos que cambian se reciben aparte del Pedido (mismo objeto que cambia por dentro: strong skipping)
@Composable
private fun TarjetaPedidoCliente(
    pedido: Pedido,
    estadoPedido: EstadoPedido,
    etapa: String,
    progreso: Float?,
    entrega: String,
    repartidor: String?,
    historial: List<EventoActividad>,
    modifier: Modifier = Modifier
) {
    var verSeguimiento by rememberSaveable(pedido.idPedido) { mutableStateOf(false) }
    Card(modifier = modifier.fillMaxWidth().testTag(tagPedidoCliente(pedido.idPedido))) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = "Pedido #${pedido.idPedido} · $etapa", fontWeight = FontWeight.Bold)
            // La barra avanza con una animación suave cada vez que el pedido cambia de etapa
            progreso?.let {
                val animado by animateFloatAsState(targetValue = it, animationSpec = tween(DURACION_PROGRESO), label = "progreso")
                LinearProgressIndicator(progress = { animado }, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp))
            }
            Text(text = pedido.detalleProductos(), style = MaterialTheme.typography.bodySmall)
            Text(text = "Entrega: $entrega", style = MaterialTheme.typography.bodySmall)
            if (estadoPedido == EstadoPedido.EN_CAMINO && repartidor != null) {
                Text(text = "Tu repartidor: $repartidor", style = MaterialTheme.typography.bodySmall)
            }
            Text(
                text = "Fecha: ${formatearFecha(pedido.fecha)} · Total: ${formatearPesos(pedido.total)}",
                style = MaterialTheme.typography.bodySmall
            )
            pedido.promocion?.let {
                Text(
                    text = "${it.nombre}: ahorraste ${formatearPesos(pedido.descuentoPromocion)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            TextButton(onClick = { verSeguimiento = !verSeguimiento }) {
                Text(if (verSeguimiento) "Ocultar seguimiento" else "Ver seguimiento")
            }
            FadeVisible(visible = verSeguimiento) { LineaTiempo(eventos = historial) }
        }
    }
}
