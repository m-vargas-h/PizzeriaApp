package cl.duoc.pizzeriaapp.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cl.duoc.pizzeriaapp.model.Cliente
import cl.duoc.pizzeriaapp.model.EventoActividad
import cl.duoc.pizzeriaapp.model.Pedido
import cl.duoc.pizzeriaapp.model.Usuario
import cl.duoc.pizzeriaapp.ui.components.comunes.BarraBusqueda
import cl.duoc.pizzeriaapp.ui.components.comunes.DialogoConfirmacion
import cl.duoc.pizzeriaapp.ui.components.comunes.FilaChipsFiltro
import cl.duoc.pizzeriaapp.ui.components.comunes.ResumenFiltro
import cl.duoc.pizzeriaapp.ui.components.comunes.Selector
import cl.duoc.pizzeriaapp.ui.components.comunes.SinResultados
import cl.duoc.pizzeriaapp.ui.components.comunes.TituloSeccion
import cl.duoc.pizzeriaapp.ui.components.formularios.FormularioCliente
import cl.duoc.pizzeriaapp.ui.components.tarjetas.HistorialClienteDialogo
import cl.duoc.pizzeriaapp.ui.viewmodel.DatosCliente
import cl.duoc.pizzeriaapp.ui.viewmodel.FiltroUsuarios
import cl.duoc.pizzeriaapp.ui.viewmodel.OrdenUsuarios
import cl.duoc.pizzeriaapp.ui.viewmodel.TipoUsuario
import cl.duoc.pizzeriaapp.ui.viewmodel.alternar
import cl.duoc.pizzeriaapp.ui.viewmodel.filtrarUsuarios
import cl.duoc.pizzeriaapp.ui.viewmodel.ValidacionCliente

// Gestión de clientes (CRUD): registrar, editar y eliminar clientes, y listado de usuarios (clientes y repartidores)
// Vista sin lógica: recibe la lista ya armada y delega las operaciones y la validación a RegistroViewModel
@Composable
fun ClientesScreen(
    usuarios: List<Usuario>,
    modifier: Modifier = Modifier,
    // Mientras hay una operación en curso, los botones se deshabilitan para evitar operaciones duplicadas
    cargando: Boolean = false,
    // idCliente null: registro nuevo · con id: edición
    onGuardarCliente: (idCliente: Int?, datos: DatosCliente) -> Unit,
    onEliminarCliente: (Cliente) -> Unit = {},
    validarCliente: (nombre: String, telefono: String, correo: String) -> ValidacionCliente,
    // Búsqueda, filtro por tipo y orden (el filtro vive en MainViewModel)
    filtro: FiltroUsuarios = FiltroUsuarios(),
    onCambiarFiltro: (FiltroUsuarios) -> Unit = {},
    // Historial de cada cliente (registro de actividades de la jornada)
    historialDe: (idCliente: Int) -> List<EventoActividad> = { emptyList() },
    pedidosDe: (idCliente: Int) -> List<Pedido> = { emptyList() }
) {
    val visibles = remember(usuarios, filtro) { filtrarUsuarios(usuarios, filtro) }
    // rememberSaveable: el formulario abierto se mantiene al rotar la pantalla
    var mostrarFormularioCliente by rememberSaveable { mutableStateOf(false) }
    // Se guarda el id (no el objeto) para conservar la edición o la confirmación al rotar
    var idClienteAEditar by rememberSaveable { mutableStateOf<Int?>(null) }
    var idClienteAEliminar by rememberSaveable { mutableStateOf<Int?>(null) }
    var idClienteHistorial by rememberSaveable { mutableStateOf<Int?>(null) }
    val clientes = usuarios.filterIsInstance<Cliente>()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Button(
                onClick = { mostrarFormularioCliente = true },
                enabled = !cargando,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Registrar cliente")
            }
        }
        item { TituloSeccion("Usuarios registrados") }
        item {
            ControlesUsuarios(filtro = filtro, onCambiar = onCambiarFiltro, mostrados = visibles.size, total = usuarios.size)
        }
        if (visibles.isEmpty()) {
            item {
                SinResultados(texto = "Ningún usuario coincide con la búsqueda", onLimpiar = { onCambiarFiltro(filtro.limpio()) })
            }
        }
        // key + animateItem: al filtrar u ordenar, las filas se desplazan suavemente a su nueva posición
        items(
            visibles,
            key = { usuario -> if (usuario is Cliente) "c${usuario.id}" else "r${usuario.nombre}" },
            contentType = { "usuario" }
        ) { usuario ->
            // Textos calculados aquí: Cliente cambia por dentro al editarse (mismo objeto), y con strong skipping
            // la fila solo se vuelve a dibujar si cambia alguno de sus parámetros
            FilaUsuario(
                modifier = Modifier.animateItem(),
                usuario = usuario,
                descripcion = if (usuario is Cliente) "#${usuario.id} · ${usuario.describir()}" else usuario.describir(),
                contacto = usuario.contacto(),
                preferencias = (usuario as? Cliente)?.preferencias?.takeIf { it.isNotBlank() },
                accionesHabilitadas = !cargando,
                onEditar = { idClienteAEditar = it.id },
                onHistorial = { idClienteHistorial = it.id },
                onEliminar = { idClienteAEliminar = it.id }
            )
        }
    }

    if (mostrarFormularioCliente) {
        FormularioCliente(
            validar = validarCliente,
            onGuardar = { onGuardarCliente(null, it) },
            onCerrar = { mostrarFormularioCliente = false }
        )
    }

    clientes.firstOrNull { it.id == idClienteAEditar }?.let { cliente ->
        FormularioCliente(
            validar = validarCliente,
            onGuardar = { onGuardarCliente(cliente.id, it) },
            onCerrar = { idClienteAEditar = null },
            clienteInicial = cliente
        )
    }

    clientes.firstOrNull { it.id == idClienteHistorial }?.let { cliente ->
        HistorialClienteDialogo(
            cliente = cliente,
            pedidos = pedidosDe(cliente.id),
            eventos = historialDe(cliente.id),
            onCerrar = { idClienteHistorial = null }
        )
    }

    clientes.firstOrNull { it.id == idClienteAEliminar }?.let { cliente ->
        DialogoConfirmacion(
            titulo = "¿Eliminar a ${cliente.nombre}?",
            texto = "Se quitará del registro de clientes. Sus pedidos finalizados se conservan en el historial.",
            textoConfirmar = "Eliminar cliente",
            onConfirmar = { onEliminarCliente(cliente) },
            onCerrar = { idClienteAEliminar = null }
        )
    }
}

// Búsqueda (nombre, contacto, dirección o preferencias), filtro por tipo de usuario y orden
@Composable
private fun ControlesUsuarios(
    filtro: FiltroUsuarios,
    onCambiar: (FiltroUsuarios) -> Unit,
    mostrados: Int,
    total: Int
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BarraBusqueda(
            texto = filtro.texto,
            onCambiar = { onCambiar(filtro.copy(texto = it)) },
            etiqueta = "Buscar usuarios",
            ayuda = "Nombre, teléfono, correo, dirección o preferencias"
        )
        FilaChipsFiltro(
            opciones = TipoUsuario.entries,
            seleccionados = filtro.tipos,
            texto = { it.descripcion },
            onAlternar = { onCambiar(filtro.copy(tipos = filtro.tipos.alternar(it))) },
            onTodos = { onCambiar(filtro.copy(tipos = emptySet())) }
        )
        Selector(
            etiqueta = "Ordenar por",
            seleccionado = filtro.orden,
            opciones = OrdenUsuarios.entries,
            texto = { it.descripcion },
            onSeleccionar = { onCambiar(filtro.copy(orden = it)) }
        )
        ResumenFiltro(mostrados = mostrados, total = total, filtroActivo = filtro.activo, onLimpiar = { onCambiar(filtro.limpio()) })
    }
}

// Clientes: id, datos, preferencias y botones de editar y eliminar · Repartidores: solo sus datos
@Composable
private fun FilaUsuario(
    usuario: Usuario,
    descripcion: String,
    contacto: String,
    preferencias: String?,
    accionesHabilitadas: Boolean,
    onEditar: (Cliente) -> Unit,
    onHistorial: (Cliente) -> Unit,
    onEliminar: (Cliente) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            // Los clientes muestran su id (asignado por Registro); los repartidores no tienen
            Text(text = descripcion)
            Text(text = contacto, style = MaterialTheme.typography.bodySmall)
            preferencias?.let { Text(text = "Preferencias: $it", style = MaterialTheme.typography.bodySmall) }
        }
        if (usuario is Cliente) {
            IconButton(onClick = { onHistorial(usuario) }) {
                Icon(imageVector = Icons.Filled.DateRange, contentDescription = "Historial de ${usuario.nombre}")
            }
            IconButton(onClick = { onEditar(usuario) }, enabled = accionesHabilitadas) {
                Icon(imageVector = Icons.Filled.Edit, contentDescription = "Editar cliente ${usuario.nombre}")
            }
            IconButton(onClick = { onEliminar(usuario) }, enabled = accionesHabilitadas) {
                Icon(imageVector = Icons.Filled.Delete, contentDescription = "Eliminar cliente ${usuario.nombre}")
            }
        }
    }
}
