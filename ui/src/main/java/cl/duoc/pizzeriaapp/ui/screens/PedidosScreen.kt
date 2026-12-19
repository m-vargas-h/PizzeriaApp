package cl.duoc.pizzeriaapp.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.duoc.pizzeriaapp.data.EstadoPizzeria
import cl.duoc.pizzeriaapp.model.Cliente
import cl.duoc.pizzeriaapp.model.EstadoPedido
import cl.duoc.pizzeriaapp.model.EventoActividad
import cl.duoc.pizzeriaapp.model.Pedido
import cl.duoc.pizzeriaapp.model.SolicitudPedido
import cl.duoc.pizzeriaapp.model.TipoEntrega
import cl.duoc.pizzeriaapp.ui.components.comunes.BarraBusqueda
import cl.duoc.pizzeriaapp.ui.components.comunes.DialogoConfirmacion
import cl.duoc.pizzeriaapp.ui.components.comunes.FilaChipsFiltro
import cl.duoc.pizzeriaapp.ui.components.comunes.ResumenFiltro
import cl.duoc.pizzeriaapp.ui.components.comunes.Selector
import cl.duoc.pizzeriaapp.ui.components.comunes.SinResultados
import cl.duoc.pizzeriaapp.ui.components.formularios.FormularioEntrega
import cl.duoc.pizzeriaapp.ui.components.formularios.FormularioPedido
import cl.duoc.pizzeriaapp.ui.components.comunes.TituloSeccion
import cl.duoc.pizzeriaapp.ui.components.animaciones.FadeVisible
import cl.duoc.pizzeriaapp.ui.components.tarjetas.LineaTiempo
import cl.duoc.pizzeriaapp.ui.viewmodel.ESTADOS_FILTRABLES
import cl.duoc.pizzeriaapp.ui.viewmodel.EntradaPedido
import cl.duoc.pizzeriaapp.ui.viewmodel.FiltroPedidos
import cl.duoc.pizzeriaapp.ui.viewmodel.OrdenPedidos
import cl.duoc.pizzeriaapp.ui.viewmodel.RangoFecha
import cl.duoc.pizzeriaapp.ui.viewmodel.SIN_REPARTIDOR
import cl.duoc.pizzeriaapp.ui.viewmodel.alternar
import cl.duoc.pizzeriaapp.ui.viewmodel.filtrarPedidos
import cl.duoc.pizzeriaapp.ui.viewmodel.ValidacionEntrega
import cl.duoc.pizzeriaapp.ui.viewmodel.ValidacionPedido
import cl.duoc.pizzeriaapp.utils.formatearFecha
import cl.duoc.pizzeriaapp.utils.formatearPesos
import java.time.LocalTime

// Gestión de pedidos (CRUD): registro de pedidos nuevos, listado dinámico (LazyColumn) con acciones y totales del día
// Los totales ya vienen calculados en EstadoPizzeria; crear, avanzar, cancelar, editar la entrega y eliminar
// se delega a RegistroViewModel
@Composable
fun PedidosScreen(
    estado: EstadoPizzeria,
    modifier: Modifier = Modifier,
    // Mientras hay una operación en curso, los botones se deshabilitan para evitar acciones duplicadas
    cargando: Boolean = false,
    onCrearPedido: (SolicitudPedido) -> Unit,
    validarPedido: (EntradaPedido) -> ValidacionPedido,
    validarEntrega: (cliente: Cliente?, tipo: TipoEntrega, horaTexto: String) -> ValidacionEntrega,
    onActualizarPedido: (Pedido) -> Unit = {},
    onCancelarPedido: (Pedido) -> Unit = {},
    onActualizarEntrega: (pedido: Pedido, tipo: TipoEntrega, hora: LocalTime?, notas: String) -> Unit = { _, _, _, _ -> },
    onEliminarPedido: (Pedido) -> Unit = {},
    onExportarPedidos: () -> Unit = {},
    onCompartirPedido: (Pedido) -> Unit = {},
    // Búsqueda, filtros y orden (el filtro vive en MainViewModel)
    filtro: FiltroPedidos = FiltroPedidos(),
    onCambiarFiltro: (FiltroPedidos) -> Unit = {}
) {
    // remember: el filtrado se recalcula solo cuando cambia la jornada o el filtro, no en cada recomposición
    val visibles = remember(estado, filtro) { filtrarPedidos(estado.pedidos, filtro) }

    // rememberSaveable: el formulario abierto se mantiene al rotar la pantalla
    var mostrarFormularioPedido by rememberSaveable { mutableStateOf(false) }
    // Pedido que espera confirmación de cancelación o eliminación, o que se está editando (null = sin diálogo)
    var pedidoACancelar by remember { mutableStateOf<Pedido?>(null) }
    var pedidoAEliminar by remember { mutableStateOf<Pedido?>(null) }
    var pedidoAEditar by remember { mutableStateOf<Pedido?>(null) }

    // testTag: las pruebas instrumentadas ubican la lista y cada tarjeta por su etiqueta
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag(TAG_LISTA_PEDIDOS),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { mostrarFormularioPedido = true },
                    enabled = !cargando,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Nuevo pedido")
                }
                // Exporta la lista a otra app (lee los pedidos mediante PedidosProvider)
                OutlinedButton(
                    onClick = onExportarPedidos,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.IconSize)
                    )
                    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                    Text("Exportar")
                }
            }
        }
        item { TituloSeccion("Pedidos del día") }
        item {
            ControlesPedidos(
                filtro = filtro,
                onCambiar = onCambiarFiltro,
                repartidores = estado.repartidores.map { it.nombre },
                mostrados = visibles.size,
                total = estado.pedidos.size
            )
        }
        if (visibles.isEmpty()) {
            item {
                SinResultados(
                    texto = "Ningún pedido coincide con la búsqueda",
                    onLimpiar = { onCambiarFiltro(filtro.limpio()) }
                )
            }
        }
        // key + animateItem: un pedido nuevo aparece con fade in y, al filtrar u ordenar,
        // las tarjetas se desplazan a su nueva posición en vez de saltar
        items(visibles, key = { it.idPedido }, contentType = { "pedido" }) { pedido ->
            TarjetaPedido(
                pedido = pedido,
                estadoPedido = pedido.estado,
                nombreCliente = pedido.cliente.nombre,
                entrega = pedido.descripcionEntrega(),
                notas = pedido.notas,
                // Seguimiento: línea de tiempo del pedido (se actualiza en vivo con el StateFlow de la jornada)
                historial = estado.historialDePedido(pedido.idPedido),
                accionesHabilitadas = !cargando,
                onActualizar = { onActualizarPedido(pedido) },
                onCancelar = { pedidoACancelar = pedido },
                onEditar = { pedidoAEditar = pedido },
                onEliminar = { pedidoAEliminar = pedido },
                onCompartir = { onCompartirPedido(pedido) },
                modifier = Modifier.animateItem()
            )
        }
        item { ResumenDelDia(estado) }
    }

    if (mostrarFormularioPedido) {
        FormularioPedido(
            clientes = estado.clientes,
            productos = estado.catalogo,
            validar = validarPedido,
            onCrear = onCrearPedido,
            onCerrar = { mostrarFormularioPedido = false }
        )
    }

    pedidoACancelar?.let { pedido ->
        DialogoConfirmacion(
            titulo = "¿Cancelar el pedido #${pedido.idPedido}?",
            texto = "El pedido de ${pedido.cliente.nombre} quedará cancelado y no se podrá reactivar.",
            textoConfirmar = "Cancelar pedido",
            onConfirmar = { onCancelarPedido(pedido) },
            onCerrar = { pedidoACancelar = null }
        )
    }

    pedidoAEliminar?.let { pedido ->
        DialogoConfirmacion(
            titulo = "¿Eliminar el pedido #${pedido.idPedido}?",
            texto = "El pedido ${pedido.estado.descripcion.lowercase()} de ${pedido.cliente.nombre} se quitará del listado.",
            textoConfirmar = "Eliminar pedido",
            onConfirmar = { onEliminarPedido(pedido) },
            onCerrar = { pedidoAEliminar = null }
        )
    }

    pedidoAEditar?.let { pedido ->
        FormularioEntrega(
            pedido = pedido,
            validar = validarEntrega,
            onGuardar = { tipo, hora, notas -> onActualizarEntrega(pedido, tipo, hora, notas) },
            onCerrar = { pedidoAEditar = null }
        )
    }
}

// Título: cliente · descripción breve: estado · botones para actualizar o cancelar
// estadoPedido, entrega y notas se reciben aparte: Pedido cambia por dentro (mismo objeto), y con strong skipping
// Compose solo vuelve a dibujar la tarjeta si cambia alguno de sus parámetros
@Composable
private fun TarjetaPedido(
    pedido: Pedido,
    estadoPedido: EstadoPedido,
    nombreCliente: String,
    entrega: String,
    notas: String?,
    historial: List<EventoActividad>,
    accionesHabilitadas: Boolean,
    onActualizar: () -> Unit,
    onCancelar: () -> Unit,
    onEditar: () -> Unit,
    onEliminar: () -> Unit,
    onCompartir: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag(tagPedido(pedido.idPedido))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            // Título (cliente) y descripción breve (estado); compartir a la derecha
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "#${pedido.idPedido} - $nombreCliente", fontWeight = FontWeight.Bold)
                    Text(
                        text = estadoPedido.descripcion,
                        color = colorEstado(estadoPedido),
                        fontWeight = FontWeight.Bold
                    )
                }
                // Editar la entrega (antes de salir a reparto) y eliminar (cancelados o rechazados)
                if (pedido.puedeEditarseEntrega) {
                    IconButton(onClick = onEditar, enabled = accionesHabilitadas) {
                        Icon(imageVector = Icons.Filled.Edit, contentDescription = "Editar pedido #${pedido.idPedido}")
                    }
                }
                if (pedido.puedeEliminarse) {
                    IconButton(onClick = onEliminar, enabled = accionesHabilitadas) {
                        Icon(imageVector = Icons.Filled.Delete, contentDescription = "Eliminar pedido #${pedido.idPedido}")
                    }
                }
                IconButton(onClick = onCompartir) {
                    Icon(imageVector = Icons.Filled.Share, contentDescription = "Compartir pedido #${pedido.idPedido}")
                }
            }
            // Tipo de pizza, tamaño e ingredientes extra
            Text(text = pedido.detalleProductos(), style = MaterialTheme.typography.bodySmall)
            Text(text = "Entrega: $entrega", style = MaterialTheme.typography.bodySmall)
            notas?.let { Text(text = "Notas: $it", style = MaterialTheme.typography.bodySmall) }
            Text(
                text = "Fecha: ${formatearFecha(pedido.fecha)} | Repartidor: ${pedido.repartidor?.nombre ?: "Sin asignar"}",
                style = MaterialTheme.typography.bodySmall
            )
            if (pedido.descuento > 0) {
                Text(
                    text = "Descuento por cantidad (${Pedido.PORCENTAJE_DESCUENTO}%): -${formatearPesos(pedido.descuento)}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            // Promoción vigente en la fecha del pedido (Promo Noviembre, Promo Navidad...)
            pedido.promocion?.let { promocion ->
                Text(
                    text = "${promocion.nombre} (${promocion.porcentaje}%): -${formatearPesos(pedido.descuentoPromocion)}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Text(
                text = "Total: ${formatearPesos(pedido.total)} (IVA ${formatearPesos(pedido.iva)} incluido)",
                fontWeight = FontWeight.SemiBold
            )
            // Historial del pedido: se despliega con Fade In bajo la tarjeta
            var historialVisible by rememberSaveable(pedido.idPedido) { mutableStateOf(false) }
            TextButton(onClick = { historialVisible = !historialVisible }) {
                Text(if (historialVisible) "Ocultar historial" else "Ver historial (${historial.size})")
            }
            FadeVisible(visible = historialVisible) {
                LineaTiempo(eventos = historial, modifier = Modifier.padding(bottom = 4.dp))
            }
            // Pedidos finalizados (entregado, rechazado o cancelado): sin acciones
            if (!estadoPedido.esFinal) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                ) {
                    OutlinedButton(
                        onClick = onCancelar,
                        enabled = accionesHabilitadas && pedido.puedeCancelarse
                    ) { Text("Cancelar") }
                    Button(
                        onClick = onActualizar,
                        enabled = accionesHabilitadas && pedido.puedeAvanzar
                    ) { Text(textoActualizar(estadoPedido)) }
                }
            }
        }
    }
}

// Búsqueda (n° de pedido, cliente o producto), filtro por estado y orden siempre visibles
// "Más filtros" despliega con Fade In los filtros avanzados: tipo de entrega, rango de fechas y repartidor
@Composable
private fun ControlesPedidos(
    filtro: FiltroPedidos,
    onCambiar: (FiltroPedidos) -> Unit,
    repartidores: List<String>,
    mostrados: Int,
    total: Int
) {
    var masFiltros by rememberSaveable { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BarraBusqueda(
            texto = filtro.texto,
            onCambiar = { onCambiar(filtro.copy(texto = it)) },
            etiqueta = "Buscar pedidos",
            ayuda = "N° de pedido, cliente o producto"
        )
        Text(text = "Estado", style = MaterialTheme.typography.labelMedium)
        FilaChipsFiltro(
            opciones = ESTADOS_FILTRABLES,
            seleccionados = filtro.estados,
            texto = { it.descripcion },
            onAlternar = { onCambiar(filtro.copy(estados = filtro.estados.alternar(it))) },
            onTodos = { onCambiar(filtro.copy(estados = emptySet())) }
        )
        TextButton(onClick = { masFiltros = !masFiltros }) {
            Icon(
                imageVector = if (masFiltros) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                contentDescription = null
            )
            Text(
                if (masFiltros) "Menos filtros"
                else "Más filtros" + if (filtro.avanzadosActivos > 0) " (${filtro.avanzadosActivos})" else ""
            )
        }
        FadeVisible(visible = masFiltros) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = "Entrega", style = MaterialTheme.typography.labelMedium)
                FilaChipsFiltro(
                    opciones = TipoEntrega.entries,
                    seleccionados = filtro.entregas,
                    texto = { it.descripcion },
                    onAlternar = { onCambiar(filtro.copy(entregas = filtro.entregas.alternar(it))) },
                    onTodos = { onCambiar(filtro.copy(entregas = emptySet())) }
                )
                Selector(
                    etiqueta = "Fecha del pedido",
                    seleccionado = filtro.rango,
                    opciones = RangoFecha.entries,
                    texto = { it.descripcion },
                    onSeleccionar = { onCambiar(filtro.copy(rango = it)) }
                )
                Text(text = "Repartidor", style = MaterialTheme.typography.labelMedium)
                FilaChipsFiltro(
                    opciones = repartidores + SIN_REPARTIDOR,
                    seleccionados = filtro.repartidores,
                    texto = { it },
                    onAlternar = { onCambiar(filtro.copy(repartidores = filtro.repartidores.alternar(it))) },
                    onTodos = { onCambiar(filtro.copy(repartidores = emptySet())) }
                )
            }
        }
        Selector(
            etiqueta = "Ordenar por",
            seleccionado = filtro.orden,
            opciones = OrdenPedidos.entries,
            texto = { it.descripcion },
            onSeleccionar = { onCambiar(filtro.copy(orden = it)) }
        )
        ResumenFiltro(
            mostrados = mostrados,
            total = total,
            filtroActivo = filtro.activo,
            onLimpiar = { onCambiar(filtro.limpio()) }
        )
    }
}

// Etiquetas para las pruebas instrumentadas
const val TAG_LISTA_PEDIDOS = "lista_pedidos"
fun tagPedido(idPedido: Long) = "pedido_$idPedido"

// Texto del botón Actualizar: indica la siguiente etapa del pedido
private fun textoActualizar(estado: EstadoPedido): String = when (estado) {
    EstadoPedido.EN_PREPARACION -> "Marcar listo"
    EstadoPedido.LISTO -> "Despachar"
    EstadoPedido.EN_CAMINO -> "Marcar entregado"
    else -> "Actualizar"
}

@Composable
private fun colorEstado(estado: EstadoPedido): Color = when (estado) {
    EstadoPedido.RECHAZADO -> MaterialTheme.colorScheme.error
    EstadoPedido.CANCELADO -> MaterialTheme.colorScheme.outline
    EstadoPedido.ENTREGADO -> MaterialTheme.colorScheme.primary
    else -> MaterialTheme.colorScheme.tertiary
}

// Totales del día (calculados en EstadoPizzeria): los pedidos rechazados y cancelados no suman al total vendido
@Composable
private fun ResumenDelDia(estado: EstadoPizzeria) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(text = "Entregados: ${estado.pedidosEntregados} | En curso: ${estado.pedidosEnCurso}")
            Text(text = "Rechazados: ${estado.pedidosRechazados} | Cancelados: ${estado.pedidosCancelados}")
            Text(text = "Total vendido: ${formatearPesos(estado.totalVendido)}", fontWeight = FontWeight.Bold)
        }
    }
}
