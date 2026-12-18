package cl.duoc.pizzeriaapp.ui.components.formularios

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import cl.duoc.pizzeriaapp.ui.viewmodel.ValidacionCliente

// Formulario para registrar un cliente: solo guarda lo que se escribe y muestra los errores
// La validación la hace RegistroViewModel (validar), así el Composable no tiene reglas de negocio
@Composable
fun FormularioCliente(
    validar: (nombre: String, telefono: String, correo: String) -> ValidacionCliente,
    onRegistrar: (nombre: String, telefono: String, correo: String, direccion: String) -> Unit,
    onCerrar: () -> Unit
) {
    var nombre by rememberSaveable { mutableStateOf("") }
    var telefono by rememberSaveable { mutableStateOf("") }
    var correo by rememberSaveable { mutableStateOf("") }
    var direccion by rememberSaveable { mutableStateOf("") }

    val validacion = validar(nombre, telefono, correo)

    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Registrar cliente") },
        text = {
            // verticalScroll: en horizontal el diálogo tiene poca altura; los campos se desplazan en vez de cortarse
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = nombre,
                    onValueChange = { nombre = it },
                    label = { Text("Nombre *") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = telefono,
                    onValueChange = { telefono = it },
                    label = { Text("Teléfono") },
                    singleLine = true,
                    isError = validacion.errorTelefono != null,
                    supportingText = { validacion.errorTelefono?.let { Text(it) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                )
                OutlinedTextField(
                    value = correo,
                    onValueChange = { correo = it },
                    label = { Text("Correo") },
                    singleLine = true,
                    isError = validacion.errorCorreo != null,
                    supportingText = { validacion.errorCorreo?.let { Text(it) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                )
                OutlinedTextField(
                    value = direccion,
                    onValueChange = { direccion = it },
                    label = { Text("Dirección") },
                    supportingText = { Text("Vacía: retiro en local") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onRegistrar(nombre, telefono, correo, direccion)
                    onCerrar()
                },
                enabled = validacion.esValido
            ) { Text("Registrar") }
        },
        dismissButton = {
            TextButton(onClick = onCerrar) { Text("Cancelar") }
        }
    )
}
