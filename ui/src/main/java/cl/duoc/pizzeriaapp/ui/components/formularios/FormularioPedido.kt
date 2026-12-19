package cl.duoc.pizzeriaapp.ui.components.formularios

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import cl.duoc.pizzeriaapp.model.Cliente
import cl.duoc.pizzeriaapp.model.IngredienteExtra
import cl.duoc.pizzeriaapp.model.Pizza
import cl.duoc.pizzeriaapp.model.Producto
import cl.duoc.pizzeriaapp.model.SolicitudPedido
import cl.duoc.pizzeriaapp.model.TamanoPizza
import cl.duoc.pizzeriaapp.model.TipoEntrega
import cl.duoc.pizzeriaapp.ui.components.comunes.Selector
import cl.duoc.pizzeriaapp.ui.viewmodel.EntradaPedido
import cl.duoc.pizzeriaapp.ui.viewmodel.ValidacionPedido
import cl.duoc.pizzeriaapp.utils.formatearPesos

// Formulario para crear un pedido: cliente, producto, tamaño y extras (solo pizzas), cantidad y entrega
// La validación la hace RegistroViewModel (validar): devuelve los errores, el subtotal y la solicitud lista para crear
@Composable
fun FormularioPedido(
    clientes: List<Cliente>,
    productos: List<Producto>,
    validar: (EntradaPedido) -> ValidacionPedido,
    onCrear: (SolicitudPedido) -> Unit,
    onCerrar: () -> Unit
) {
    // rememberSaveable con el identificador elegido (retroalimentación semana 7): la selección se conserva al rotar
    // y sigue apuntando al mismo registro aunque cambie el orden de la lista o se agreguen clientes
    // Cliente: id único que asigna Registro · Producto y extras: nombre, único en el catálogo (regla de su equals)
    var clienteIdSeleccionado by rememberSaveable { mutableStateOf<Int?>(null) }
    var productoSeleccionado by rememberSaveable { mutableStateOf<String?>(null) }
    var cantidadTexto by rememberSaveable { mutableStateOf("1") }
    var tamano by rememberSaveable { mutableStateOf(TamanoPizza.MEDIANA) }
    // Nombres de los extras marcados, separados por "|" (texto: se guarda sin problemas al rotar)
    var extrasSeleccionados by rememberSaveable { mutableStateOf("") }
    // null: la entrega que corresponde al cliente (despacho si tiene dirección)
    var tipoElegido by rememberSaveable { mutableStateOf<TipoEntrega?>(null) }
    var horaTexto by rememberSaveable { mutableStateOf("") }
    var notas by rememberSaveable { mutableStateOf("") }

    val cliente = clientes.firstOrNull { it.id == clienteIdSeleccionado }
    val producto = productos.firstOrNull { it.nombre == productoSeleccionado }
    val extrasDisponibles = productos.filterIsInstance<IngredienteExtra>()
    val nombresExtras = extrasSeleccionados.split("|").filter { it.isNotBlank() }.toSet()
    val extras = extrasDisponibles.filter { it.nombre in nombresExtras }
    val tipoEntrega = tipoElegido ?: cliente?.let { TipoEntrega.porDefecto(it) } ?: TipoEntrega.DESPACHO

    val validacion = validar(
        EntradaPedido(cliente, producto, cantidadTexto, tamano, extras, tipoEntrega, horaTexto, notas)
    )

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
                // Preferencias de compra del cliente: ayudan a armar el pedido a su gusto
                cliente?.preferencias?.takeIf { it.isNotBlank() }?.let {
                    Text(text = "Preferencias: $it", style = MaterialTheme.typography.bodySmall)
                }
                Selector(
                    etiqueta = "Producto",
                    seleccionado = producto,
                    opciones = productos,
                    texto = { "${it.nombre} - ${formatearPesos(it.precio)}" },
                    onSeleccionar = { productoSeleccionado = it.nombre }
                )
                // Tamaño e ingredientes extra: solo para pizzas
                if (producto is Pizza) {
                    Selector(
                        etiqueta = "Tamaño",
                        seleccionado = tamano,
                        opciones = TamanoPizza.entries,
                        texto = { "${it.descripcion} (${it.porcentajePrecio}% del precio)" },
                        onSeleccionar = { tamano = it }
                    )
                    Text(text = "Ingredientes extra", style = MaterialTheme.typography.labelMedium)
                    extrasDisponibles.forEach { extra ->
                        val marcado = extra.nombre in nombresExtras
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = marcado,
                                onCheckedChange = { activo ->
                                    extrasSeleccionados = (if (activo) nombresExtras + extra.nombre else nombresExtras - extra.nombre)
                                        .joinToString("|")
                                }
                            )
                            Text("${extra.ingrediente} (+${formatearPesos(extra.precio)})")
                        }
                    }
                }
                OutlinedTextField(
                    value = cantidadTexto,
                    onValueChange = { cantidadTexto = it },
                    label = { Text("Cantidad") },
                    singleLine = true,
                    isError = validacion.errorCantidad != null,
                    supportingText = { validacion.errorCantidad?.let { Text(it) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                CamposEntrega(
                    tipo = tipoEntrega,
                    onTipo = { tipoElegido = it },
                    horaTexto = horaTexto,
                    onHora = { horaTexto = it },
                    notas = notas,
                    onNotas = { notas = it },
                    validacion = validacion.entrega
                )
                // Guía al usuario: qué falta para poder crear el pedido
                if (validacion.faltaSeleccion) {
                    Text(
                        text = "Elige un cliente y un producto para crear el pedido",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                // Vista previa del precio (los descuentos se aplican al crear el pedido)
                validacion.subtotal?.let {
                    Text(text = "Subtotal: ${formatearPesos(it)} (antes de descuentos)", fontWeight = FontWeight.SemiBold)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    validacion.solicitud?.let {
                        onCrear(it)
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
