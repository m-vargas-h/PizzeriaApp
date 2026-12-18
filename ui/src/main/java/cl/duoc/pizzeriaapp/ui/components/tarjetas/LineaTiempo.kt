package cl.duoc.pizzeriaapp.ui.components.tarjetas

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import cl.duoc.pizzeriaapp.model.EstadoPedido
import cl.duoc.pizzeriaapp.model.EventoActividad
import cl.duoc.pizzeriaapp.model.TipoEvento
import cl.duoc.pizzeriaapp.utils.formatearFechaHora

// Línea de tiempo del registro de actividades: un punto por evento unido por una línea vertical
// Cada evento muestra qué pasó, cuándo y quién lo hizo
@Composable
fun LineaTiempo(eventos: List<EventoActividad>, modifier: Modifier = Modifier) {
    if (eventos.isEmpty()) {
        Text(
            text = "Sin actividad registrada",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier
        )
        return
    }
    Column(modifier = modifier.fillMaxWidth()) {
        eventos.forEachIndexed { indice, evento ->
            FilaEvento(evento = evento, esUltimo = indice == eventos.lastIndex)
        }
    }
}

// IntrinsicSize.Min: la línea vertical mide lo mismo que el texto del evento
@Composable
private fun FilaEvento(evento: EventoActividad, esUltimo: Boolean) {
    val color = colorEvento(evento)
    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        Column(
            modifier = Modifier.width(20.dp).fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 4.dp)
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            if (!esUltimo) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .weight(1f)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )
            }
        }
        Column(
            modifier = Modifier.padding(start = 8.dp, bottom = if (esUltimo) 0.dp else 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(text = evento.descripcion, style = MaterialTheme.typography.bodySmall)
            Text(
                text = "${formatearFechaHora(evento.fechaHora)} · ${evento.responsable}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// Color del punto: según el estado al que llegó el pedido, o el tipo de evento si no es un cambio de estado
@Composable
private fun colorEvento(evento: EventoActividad): Color = when {
    evento.tipo == TipoEvento.PEDIDO_ELIMINADO || evento.tipo == TipoEvento.CLIENTE_ELIMINADO ->
        MaterialTheme.colorScheme.outline
    evento.tipo != TipoEvento.CAMBIO_ESTADO -> MaterialTheme.colorScheme.secondary
    evento.estado == EstadoPedido.RECHAZADO -> MaterialTheme.colorScheme.error
    evento.estado == EstadoPedido.CANCELADO -> MaterialTheme.colorScheme.outline
    evento.estado == EstadoPedido.ENTREGADO -> MaterialTheme.colorScheme.primary
    else -> MaterialTheme.colorScheme.tertiary
}
