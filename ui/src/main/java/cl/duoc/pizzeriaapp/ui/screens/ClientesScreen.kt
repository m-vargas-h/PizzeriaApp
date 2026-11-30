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
import cl.duoc.pizzeriaapp.data.EstadoPizzeria
import cl.duoc.pizzeriaapp.model.Usuario
import cl.duoc.pizzeriaapp.ui.components.FormularioCliente
import cl.duoc.pizzeriaapp.ui.components.TituloSeccion

// Gestión de clientes: registro de clientes y listado de usuarios (clientes y repartidores)
@Composable
fun ClientesScreen(
    estado: EstadoPizzeria,
    modifier: Modifier = Modifier,
    // Mientras hay una operación en curso, el botón se deshabilita para evitar registros duplicados
    cargando: Boolean = false,
    onRegistrarCliente: (nombre: String, telefono: String, correo: String, direccion: String) -> Unit
) {
    // rememberSaveable: el formulario abierto se mantiene al rotar la pantalla
    var mostrarFormularioCliente by rememberSaveable { mutableStateOf(false) }
    // Polimorfismo: clientes y repartidores se tratan como Usuario
    val usuarios: List<Usuario> = estado.clientes + estado.repartidores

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
            onRegistrar = onRegistrarCliente,
            onCerrar = { mostrarFormularioCliente = false }
        )
    }
}

@Composable
private fun FilaUsuario(usuario: Usuario) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(text = usuario.describir())
        Text(text = usuario.contacto(), style = MaterialTheme.typography.bodySmall)
    }
}
