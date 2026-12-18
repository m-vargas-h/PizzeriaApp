package cl.duoc.pizzeriaapp.ui.components.formularios

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import cl.duoc.pizzeriaapp.model.Cliente
import cl.duoc.pizzeriaapp.model.Producto
import cl.duoc.pizzeriaapp.ui.viewmodel.ValidacionPedido
import cl.duoc.pizzeriaapp.utils.formatearPesos

// Formulario para crear un pedido de un producto: cliente y producto se eligen de las listas registradas
// La validación la hace RegistroViewModel (validar); el Composable solo muestra el resultado
@Composable
fun FormularioPedido(
    clientes: List<Cliente>,
    productos: List<Producto>,
    validar: (cliente: Cliente?, producto: Producto?, cantidadTexto: String) -> ValidacionPedido,
    onCrear: (cliente: Cliente, producto: Producto, cantidad: Int, notas: String) -> Unit,
    onCerrar: () -> Unit
) {
    // rememberSaveable con el identificador elegido (retroalimentación semana 7): la selección se conserva al rotar
    // y sigue apuntando al mismo registro aunque cambie el orden de la lista o se agreguen clientes
    // Cliente: id único que asigna Registro · Producto: nombre, único en el catálogo (regla de su equals)
    var clienteIdSeleccionado by rememberSaveable { mutableStateOf<Int?>(null) }
    var productoSeleccionado by rememberSaveable { mutableStateOf<String?>(null) }
    val cliente = clientes.firstOrNull { it.id == clienteIdSeleccionado }
    val producto = productos.firstOrNull { it.nombre == productoSeleccionado }
    var cantidadTexto by rememberSaveable { mutableStateOf("1") }
    var notas by rememberSaveable { mutableStateOf("") }

    val validacion = validar(cliente, producto, cantidadTexto)
    val clienteElegido = cliente
    val productoElegido = producto
    val cantidad = validacion.cantidad

    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Nuevo pedido") },
        text = {
            // verticalScroll: en horizontal el diálogo tiene poca altura; los campos se desplazan en vez de cortarse
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Selector(
                    etiqueta = "Cliente",
                    seleccionado = cliente,
                    opciones = clientes,
                    texto = { it.nombre },
                    onSeleccionar = { clienteIdSeleccionado = it.id }
                )
                Selector(
                    etiqueta = "Producto",
                    seleccionado = producto,
                    opciones = productos,
                    texto = { "${it.nombre} - ${formatearPesos(it.precio)}" },
                    onSeleccionar = { productoSeleccionado = it.nombre }
                )
                OutlinedTextField(
                    value = cantidadTexto,
                    onValueChange = { cantidadTexto = it },
                    label = { Text("Cantidad") },
                    singleLine = true,
                    isError = validacion.errorCantidad != null,
                    supportingText = { validacion.errorCantidad?.let { Text(it) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(
                    value = notas,
                    onValueChange = { notas = it },
                    label = { Text("Notas (opcional)") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (clienteElegido != null && productoElegido != null && cantidad != null) {
                        onCrear(clienteElegido, productoElegido, cantidad, notas)
                        onCerrar()
                    }
                },
                enabled = validacion.esValido
            ) { Text("Crear pedido") }
        },
        dismissButton = {
            TextButton(onClick = onCerrar) { Text("Cancelar") }
        }
    )
}

// Lista desplegable genérica: un botón muestra la opción elegida y abre el menú
@Composable
private fun <T> Selector(
    etiqueta: String,
    seleccionado: T?,
    opciones: List<T>,
    texto: (T) -> String,
    onSeleccionar: (T) -> Unit
) {
    var expandido by remember { mutableStateOf(false) }
    Column {
        Text(text = etiqueta, style = MaterialTheme.typography.labelMedium)
        Box {
            OutlinedButton(onClick = { expandido = true }, modifier = Modifier.fillMaxWidth()) {
                Text(seleccionado?.let(texto) ?: "Seleccionar")
            }
            DropdownMenu(expanded = expandido, onDismissRequest = { expandido = false }) {
                opciones.forEach { opcion ->
                    DropdownMenuItem(
                        text = { Text(texto(opcion)) },
                        onClick = {
                            onSeleccionar(opcion)
                            expandido = false
                        }
                    )
                }
            }
        }
    }
}
