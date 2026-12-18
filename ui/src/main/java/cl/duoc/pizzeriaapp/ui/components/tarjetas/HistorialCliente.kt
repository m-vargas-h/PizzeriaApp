package cl.duoc.pizzeriaapp.ui.components.tarjetas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.duoc.pizzeriaapp.model.Cliente
import cl.duoc.pizzeriaapp.model.EstadoPedido
import cl.duoc.pizzeriaapp.model.EventoActividad
import cl.duoc.pizzeriaapp.model.Pedido
import cl.duoc.pizzeriaapp.utils.formatearPesos

// Historial de un cliente: resumen de sus pedidos y todas sus actividades (la más reciente primero)
@Composable
fun HistorialClienteDialogo(
    cliente: Cliente,
    pedidos: List<Pedido>,
    eventos: List<EventoActividad>,
    onCerrar: () -> Unit
) {
    // Los pedidos rechazados y cancelados no suman a lo comprado (misma regla que el total vendido)
    val validos = pedidos.filter { it.estado != EstadoPedido.RECHAZADO && it.estado != EstadoPedido.CANCELADO }
    val enCurso = pedidos.count { !it.estado.esFinal }

    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Historial de ${cliente.nombre}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Pedidos: ${pedidos.size} · En curso: $enCurso · Total comprado: ${formatearPesos(validos.sumOf { it.total })}",
                    fontWeight = FontWeight.SemiBold
                )
                if (cliente.preferencias.isNotBlank()) {
                    Text(text = "Preferencias: ${cliente.preferencias}", style = MaterialTheme.typography.bodySmall)
                }
                LineaTiempo(eventos = eventos)
            }
        },
        confirmButton = {
            TextButton(onClick = onCerrar) { Text("Cerrar") }
        }
    )
}
