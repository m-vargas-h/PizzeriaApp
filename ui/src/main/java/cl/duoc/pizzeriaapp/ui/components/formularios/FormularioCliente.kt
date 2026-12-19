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
import cl.duoc.pizzeriaapp.model.Cliente
import cl.duoc.pizzeriaapp.model.RETIRO_EN_LOCAL
import cl.duoc.pizzeriaapp.ui.viewmodel.DatosCliente
import cl.duoc.pizzeriaapp.ui.viewmodel.ValidacionCliente
import cl.duoc.pizzeriaapp.utils.CORREO_POR_DEFECTO
import cl.duoc.pizzeriaapp.utils.TELEFONO_POR_DEFECTO

// Formulario para registrar o editar un cliente: solo guarda lo que se escribe y muestra los errores
// clienteInicial null: registro nuevo · con cliente: edición con sus datos actuales
// La validación la hace RegistroViewModel (validar), así el Composable no tiene reglas de negocio
@Composable
fun FormularioCliente(
    validar: (nombre: String, telefono: String, correo: String) -> ValidacionCliente,
    onGuardar: (DatosCliente) -> Unit,
    onCerrar: () -> Unit,
    clienteInicial: Cliente? = null
) {
    // Los valores por defecto (teléfono, correo y dirección no válidos o vacíos) se muestran como campo vacío
    val clave = clienteInicial?.id
    var nombre by rememberSaveable(clave) { mutableStateOf(clienteInicial?.nombre.orEmpty()) }
    var nombreTocado by rememberSaveable(clave) { mutableStateOf(false) }
    var telefono by rememberSaveable(clave) {
        mutableStateOf(clienteInicial?.telefono?.takeIf { it != TELEFONO_POR_DEFECTO }.orEmpty())
    }
    var correo by rememberSaveable(clave) {
        mutableStateOf(clienteInicial?.correo?.takeIf { it != CORREO_POR_DEFECTO }.orEmpty())
    }
    var direccion by rememberSaveable(clave) {
        mutableStateOf(clienteInicial?.direccion?.takeIf { it != RETIRO_EN_LOCAL }.orEmpty())
    }
    var preferencias by rememberSaveable(clave) { mutableStateOf(clienteInicial?.preferencias.orEmpty()) }

    val validacion = validar(nombre, telefono, correo)
    val esEdicion = clienteInicial != null
    // El error del nombre se muestra una vez que el usuario lo escribió o empezó a llenar otros campos,
    // así sabe por qué el botón sigue deshabilitado (y no aparece en rojo apenas se abre el formulario)
    val mostrarErrorNombre = esEdicion || nombreTocado || telefono.isNotEmpty() || correo.isNotEmpty() || direccion.isNotEmpty()

    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text(if (esEdicion) "Editar cliente #${clienteInicial?.id}" else "Registrar cliente") },
        text = {
            // verticalScroll: en horizontal el diálogo tiene poca altura; los campos se desplazan en vez de cortarse
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = nombre,
                    onValueChange = {
                        nombre = it
                        nombreTocado = true
                    },
                    label = { Text("Nombre *") },
                    singleLine = true,
                    isError = mostrarErrorNombre && validacion.errorNombre != null,
                    supportingText = { if (mostrarErrorNombre) validacion.errorNombre?.let { Text(it) } }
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
                OutlinedTextField(
                    value = preferencias,
                    onValueChange = { preferencias = it },
                    label = { Text("Preferencias de compra") },
                    supportingText = { Text("Ej.: sin cebolla, paga con tarjeta") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onGuardar(DatosCliente(nombre, telefono, correo, direccion, preferencias))
                    onCerrar()
                },
                enabled = validacion.esValido
            ) { Text(if (esEdicion) "Guardar" else "Registrar") }
        },
        dismissButton = {
            TextButton(onClick = onCerrar) { Text("Cancelar") }
        }
    )
}
