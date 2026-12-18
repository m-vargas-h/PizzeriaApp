package cl.duoc.pizzeriaapp.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cl.duoc.pizzeriaapp.model.Cliente
import cl.duoc.pizzeriaapp.model.Usuario
import cl.duoc.pizzeriaapp.ui.components.formularios.FormularioCliente
import cl.duoc.pizzeriaapp.ui.components.comunes.TituloSeccion
import cl.duoc.pizzeriaapp.ui.viewmodel.ValidacionCliente

// Gestión de clientes: registro de clientes y listado de usuarios (clientes y repartidores)
// Vista sin lógica: recibe la lista ya armada y delega registro y validación a RegistroViewModel
@Composable
fun ClientesScreen(
    usuarios: List<Usuario>,
    modifier: Modifier = Modifier,
    // Mientras hay una operación en curso, el botón se deshabilita para evitar registros duplicados
    cargando: Boolean = false,
    onRegistrarCliente: (nombre: String, telefono: String, correo: String, direccion: String) -> Unit,
    validarCliente: (nombre: String, telefono: String, correo: String) -> ValidacionCliente
) {
    // rememberSaveable: el formulario abierto se mantiene al rotar la pantalla
    var mostrarFormularioCliente by rememberSaveable { mutableStateOf(false) }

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
        items(usuarios) { usuario -> FilaUsuario(usuario) }
    }

    if (mostrarFormularioCliente) {
        FormularioCliente(
            validar = validarCliente,
            onRegistrar = onRegistrarCliente,
            onCerrar = { mostrarFormularioCliente = false }
        )
    }
}

@Composable
private fun FilaUsuario(usuario: Usuario) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        // Los clientes muestran su id (asignado por Registro); los repartidores no tienen
        Text(text = if (usuario is Cliente) "#${usuario.id} · ${usuario.describir()}" else usuario.describir())
        Text(text = usuario.contacto(), style = MaterialTheme.typography.bodySmall)
    }
}
