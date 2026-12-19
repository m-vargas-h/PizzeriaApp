package cl.duoc.pizzeriaapp.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cl.duoc.pizzeriaapp.data.EstadoPizzeria
import cl.duoc.pizzeriaapp.model.Cliente
import cl.duoc.pizzeriaapp.model.Pedido
import cl.duoc.pizzeriaapp.ui.components.progreso.BarraProgreso
import cl.duoc.pizzeriaapp.ui.components.progreso.CargaPantallaCompleta
import cl.duoc.pizzeriaapp.ui.components.progreso.ErrorCarga
import cl.duoc.pizzeriaapp.ui.navigation.Pantalla
import cl.duoc.pizzeriaapp.ui.viewmodel.MainViewModel
import cl.duoc.pizzeriaapp.ui.viewmodel.ProductoConsulta
import cl.duoc.pizzeriaapp.ui.viewmodel.ValidacionCliente
import cl.duoc.pizzeriaapp.ui.viewmodel.ValidacionPedido
import kotlinx.coroutines.flow.first
import cl.duoc.pizzeriaapp.model.SolicitudPedido
import cl.duoc.pizzeriaapp.model.TipoEntrega
import cl.duoc.pizzeriaapp.ui.viewmodel.DatosCliente
import cl.duoc.pizzeriaapp.ui.viewmodel.EntradaPedido
import cl.duoc.pizzeriaapp.ui.viewmodel.FiltroPedidos
import cl.duoc.pizzeriaapp.ui.viewmodel.FiltroProductos
import cl.duoc.pizzeriaapp.ui.viewmodel.FiltroUsuarios
import cl.duoc.pizzeriaapp.ui.viewmodel.ValidacionEntrega
import java.time.LocalTime

// Duración de las transiciones (milisegundos): la salida es más corta para que el cambio se sienta ágil
private const val DURACION_FADE_IN = 500
private const val DURACION_FADE_OUT = 300

// En tablets el contenido no se estira de borde a borde: ancho máximo centrado
private val ANCHO_MAXIMO_CONTENIDO = 840.dp

// Contenedor de pantallas: muestra la pantalla de la Activity actual (fade in al cargar los datos)
// Recibe el estado (MainViewModel) y el catálogo (ConsultaViewModel) desde PizzeriaRoute; estado es null mientras se cargan los datos
// Las acciones de los formularios se delegan a RegistroViewModel mediante los callbacks
// cargando y mensajeCarga combinan el progreso de los tres ViewModels
@Composable
fun PizzeriaScreen(
    estado: EstadoPizzeria?,
    productos: List<ProductoConsulta>,
    pantalla: Pantalla,
    modifier: Modifier = Modifier,
    cargando: Boolean = false,
    mensajeCarga: String? = null,
    // Error de la carga inicial (null = sin error) y acción para reintentarla
    errorCarga: String? = null,
    onReintentarCarga: () -> Unit = {},
    onGuardarCliente: (idCliente: Int?, datos: DatosCliente) -> Unit = { _, _ -> },
    onEliminarCliente: (Cliente) -> Unit = {},
    onCrearPedido: (SolicitudPedido) -> Unit = {},
    validarCliente: (nombre: String, telefono: String, correo: String) -> ValidacionCliente,
    validarPedido: (EntradaPedido) -> ValidacionPedido,
    validarEntrega: (cliente: Cliente?, tipo: TipoEntrega, horaTexto: String) -> ValidacionEntrega,
    onNavegar: (Pantalla) -> Unit = {},
    onActualizarPedido: (Pedido) -> Unit = {},
    onCancelarPedido: (Pedido) -> Unit = {},
    onActualizarEntrega: (pedido: Pedido, tipo: TipoEntrega, hora: LocalTime?, notas: String) -> Unit = { _, _, _, _ -> },
    onEliminarPedido: (Pedido) -> Unit = {},
    onExportarPedidos: () -> Unit = {},
    onCompartirPedido: (Pedido) -> Unit = {},
    // Solo en ConfirmacionPedidoActivity: id que viene en el enlace externo
    idPedidoSeleccionado: Long? = null,
    // Búsqueda, filtros y orden de cada listado (viven en MainViewModel y ConsultaViewModel)
    filtroPedidos: FiltroPedidos = FiltroPedidos(),
    onCambiarFiltroPedidos: (FiltroPedidos) -> Unit = {},
    filtroUsuarios: FiltroUsuarios = FiltroUsuarios(),
    onCambiarFiltroUsuarios: (FiltroUsuarios) -> Unit = {},
    filtroProductos: FiltroProductos = FiltroProductos(),
    onCambiarFiltroProductos: (FiltroProductos) -> Unit = {}
) {
    // La carga inicial falló: pantalla de error con "Reintentar" (mientras reintenta, vuelve el indicador)
    if (estado == null && errorCarga != null && !cargando) {
        ErrorCarga(mensaje = errorCarga, onReintentar = onReintentarCarga, modifier = modifier)
        return
    }

    // Carga inicial: todavía no hay datos, el indicador circular ocupa toda la pantalla
    if (estado == null) {
        CargaPantallaCompleta(
            mensaje = mensajeCarga ?: MainViewModel.MENSAJE_CARGA_INICIAL,
            modifier = modifier
        )
        return
    }

    // Pantalla que se está dibujando: cambia recién cuando termina el Fade Out de la anterior
    var pantallaMostrada by rememberSaveable { mutableStateOf(pantalla) }

    // Estado de visibilidad de la animación: parte en false y apunta a true,
    // así al cargar los datos la pantalla principal aparece con Fade In
    val visibilidad = remember { MutableTransitionState(false).apply { targetState = true } }

    // Al elegir otra opción del menú: Fade Out -> cambio de pantalla -> Fade In
    LaunchedEffect(pantalla) {
        if (pantalla != pantallaMostrada) {
            visibilidad.targetState = false
            // Espera a que la animación de salida termine (isIdle = sin animación en curso)
            snapshotFlow { visibilidad.isIdle }.first { it }
            pantallaMostrada = pantalla
            visibilidad.targetState = true
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Notificación de progreso con datos ya cargados: la barra aparece y desaparece con una transición suave
        AnimatedVisibility(
            visible = cargando,
            enter = fadeIn(animationSpec = tween(durationMillis = DURACION_FADE_OUT)) + expandVertically(),
            exit = fadeOut(animationSpec = tween(durationMillis = DURACION_FADE_OUT)) + shrinkVertically()
        ) {
            BarraProgreso(mensaje = mensajeCarga.orEmpty())
        }

        // weight(1f): la pantalla ocupa el espacio que deja libre la barra de progreso
        AnimatedVisibility(
            visibleState = visibilidad,
            modifier = Modifier.weight(1f),
            enter = fadeIn(animationSpec = tween(durationMillis = DURACION_FADE_IN)),
            exit = fadeOut(animationSpec = tween(durationMillis = DURACION_FADE_OUT))
        ) {
            // Ancho máximo centrado: en teléfonos ocupa todo; en tablets queda al centro
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                Box(
                    modifier = Modifier
                        .widthIn(max = ANCHO_MAXIMO_CONTENIDO)
                        .fillMaxSize()
                ) {
                    when (pantallaMostrada) {
                        Pantalla.INICIO -> InicioScreen(estado = estado, onNavegar = onNavegar)
                        Pantalla.CLIENTES -> ClientesScreen(
                            usuarios = estado.usuarios,
                            cargando = cargando,
                            onGuardarCliente = onGuardarCliente,
                            onEliminarCliente = onEliminarCliente,
                            validarCliente = validarCliente,
                            filtro = filtroUsuarios,
                            onCambiarFiltro = onCambiarFiltroUsuarios,
                            historialDe = estado::historialDeCliente,
                            pedidosDe = estado::pedidosDeCliente
                        )
                        Pantalla.PRODUCTOS -> ProductosScreen(
                            productos = productos,
                            filtro = filtroProductos,
                            onCambiarFiltro = onCambiarFiltroProductos
                        )
                        Pantalla.REPARTIDORES -> RepartidoresScreen(estado = estado)
                        Pantalla.PEDIDOS -> PedidosScreen(
                            estado = estado,
                            cargando = cargando,
                            onCrearPedido = onCrearPedido,
                            validarPedido = validarPedido,
                            validarEntrega = validarEntrega,
                            onActualizarPedido = onActualizarPedido,
                            onCancelarPedido = onCancelarPedido,
                            onActualizarEntrega = onActualizarEntrega,
                            onEliminarPedido = onEliminarPedido,
                            onExportarPedidos = onExportarPedidos,
                            onCompartirPedido = onCompartirPedido,
                            filtro = filtroPedidos,
                            onCambiarFiltro = onCambiarFiltroPedidos
                        )
                        Pantalla.CONFIRMACION -> {
                            val pedido = idPedidoSeleccionado?.let { estado.buscarPedido(it) }
                            ConfirmacionPedidoScreen(
                                pedido = pedido,
                                estadoPedido = pedido?.estado,
                                idPedido = idPedidoSeleccionado,
                                onCompartir = onCompartirPedido,
                                onVerPedidos = { onNavegar(Pantalla.PEDIDOS) },
                                historial = idPedidoSeleccionado?.let { estado.historialDePedido(it) }.orEmpty()
                            )
                        }
                    }
                }
            }
        }
    }
}
