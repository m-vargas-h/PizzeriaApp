package cl.duoc.pizzeriaapp.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import cl.duoc.pizzeriaapp.model.EstadoPedido
import cl.duoc.pizzeriaapp.model.EventoActividad
import cl.duoc.pizzeriaapp.model.Pedido
import cl.duoc.pizzeriaapp.ui.components.comunes.TituloSeccion
import cl.duoc.pizzeriaapp.ui.components.tarjetas.LineaTiempo
import cl.duoc.pizzeriaapp.utils.formatearFecha
import cl.duoc.pizzeriaapp.utils.formatearPesos

// Confirmación de un pedido (ConfirmacionPedidoActivity): se abre desde el enlace externo pizzeriaapp://pedido/{id}
// estadoPedido se recibe aparte por la misma razón que en TarjetaPedido (strong skipping)
@Composable
fun ConfirmacionPedidoScreen(
    pedido: Pedido?,
    estadoPedido: EstadoPedido?,
    idPedido: Long?,
    onCompartir: (Pedido) -> Unit,
    onVerPedidos: () -> Unit,
    modifier: Modifier = Modifier,
    // Seguimiento del pedido: línea de tiempo de sus actividades
    historial: List<EventoActividad> = emptyList()
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (pedido == null || estadoPedido == null) {
            Icon(
                imageVector = Icons.Filled.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(64.dp)
            )
            Text(
                text = if (idPedido == null) "El enlace no corresponde a un pedido"
                else "No se encontró el pedido #$idPedido",
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
        } else {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(64.dp)
            )
            Text(
                text = "Pedido #${pedido.idPedido}",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilaDetalle("Cliente", pedido.cliente.nombre)
                    FilaDetalle("Estado", estadoPedido.descripcion)
                    FilaDetalle("Productos", pedido.detalleProductos())
                    FilaDetalle("Entrega", pedido.descripcionEntrega())
                    FilaDetalle("Repartidor", pedido.repartidor?.nombre ?: "Sin asignar")
                    FilaDetalle("Fecha", formatearFecha(pedido.fecha))
                    FilaDetalle("Total", "${formatearPesos(pedido.total)} (IVA incluido)")
                }
            }
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    TituloSeccion("Seguimiento", modifier = Modifier.padding(bottom = 8.dp))
                    LineaTiempo(eventos = historial)
                }
            }
            Button(onClick = { onCompartir(pedido) }, modifier = Modifier.fillMaxWidth()) {
                Icon(
                    imageVector = Icons.Filled.Share,
                    contentDescription = null,
                    modifier = Modifier.size(ButtonDefaults.IconSize)
                )
                Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                Text("Compartir pedido")
            }
        }
        OutlinedButton(onClick = onVerPedidos, modifier = Modifier.fillMaxWidth()) {
            Text("Ver todos los pedidos")
        }
    }
}

@Composable
private fun FilaDetalle(etiqueta: String, valor: String) {
    Row {
        Text(text = "$etiqueta: ", fontWeight = FontWeight.SemiBold)
        Text(text = valor)
    }
}
