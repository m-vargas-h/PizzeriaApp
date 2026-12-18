package cl.duoc.pizzeriaapp.ui.components.formularios

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import cl.duoc.pizzeriaapp.model.Cliente
import cl.duoc.pizzeriaapp.model.Pedido
import cl.duoc.pizzeriaapp.model.TipoEntrega
import cl.duoc.pizzeriaapp.ui.viewmodel.ValidacionEntrega
import cl.duoc.pizzeriaapp.utils.formatearHora
import java.time.LocalTime

// Edición de un pedido antes de salir a reparto: tipo de entrega, hora y notas
// Los productos no se editan porque el inventario ya se descontó al aceptar el pedido
@Composable
fun FormularioEntrega(
    pedido: Pedido,
    validar: (cliente: Cliente?, tipo: TipoEntrega, horaTexto: String) -> ValidacionEntrega,
    onGuardar: (tipo: TipoEntrega, hora: LocalTime?, notas: String) -> Unit,
    onCerrar: () -> Unit
) {
    // key: si se edita otro pedido, los campos parten con los datos de ese pedido
    var tipo by rememberSaveable(pedido.idPedido) { mutableStateOf(pedido.tipoEntrega) }
    var horaTexto by rememberSaveable(pedido.idPedido) { mutableStateOf(pedido.horaEntrega?.let(::formatearHora).orEmpty()) }
    var notas by rememberSaveable(pedido.idPedido) { mutableStateOf(pedido.notas.orEmpty()) }

    val validacion = validar(pedido.cliente, tipo, horaTexto)

    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Editar pedido #${pedido.idPedido}") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text("${pedido.cliente.nombre} · ${pedido.detalleProductos()}")
                CamposEntrega(
                    tipo = tipo,
                    onTipo = { tipo = it },
                    horaTexto = horaTexto,
                    onHora = { horaTexto = it },
                    notas = notas,
                    onNotas = { notas = it },
                    validacion = validacion
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onGuardar(tipo, validacion.hora, notas)
                    onCerrar()
                },
                enabled = validacion.esValido
            ) { Text("Guardar") }
        },
        dismissButton = {
            TextButton(onClick = onCerrar) { Text("Cancelar") }
        }
    )
}
