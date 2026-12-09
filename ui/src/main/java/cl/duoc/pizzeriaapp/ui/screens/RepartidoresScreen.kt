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
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cl.duoc.pizzeriaapp.data.EstadoPizzeria
import cl.duoc.pizzeriaapp.model.Pedido
import cl.duoc.pizzeriaapp.model.Repartidor

// Seguimiento de repartidores (RepartidoresActivity): disponibilidad, distancia al local y pedido en camino
@Composable
fun RepartidoresScreen(estado: EstadoPizzeria, modifier: Modifier = Modifier) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Text(
                text = "Repartidores de la jornada",
                style = MaterialTheme.typography.titleLarge
            )
        }
        items(estado.repartidores, key = { it.correo }) { repartidor ->
            TarjetaRepartidor(
                repartidor = repartidor,
                pedidoEnCamino = estado.pedidoEnCaminoDe(repartidor)
            )
        }
    }
}

@Composable
private fun TarjetaRepartidor(repartidor: Repartidor, pedidoEnCamino: Pedido?) {
    // Color del ícono según disponibilidad (colores del tema Material 3)
    val colorEstado = if (repartidor.disponible) MaterialTheme.colorScheme.primary
    else MaterialTheme.colorScheme.error

    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(imageVector = Icons.Filled.LocationOn, contentDescription = null, tint = colorEstado)
            Column(modifier = Modifier.weight(1f)) {
                Text(text = repartidor.nombre, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "A ${repartidor.distanciaKm} km del local · ${repartidor.telefono}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = when {
                        pedidoEnCamino != null ->
                            "En camino con el pedido #${pedidoEnCamino.idPedido} para ${pedidoEnCamino.cliente.nombre}"
                        repartidor.disponible -> "Disponible"
                        else -> "Ocupado"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorEstado
                )
            }
        }
    }
}
