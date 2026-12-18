package cl.duoc.pizzeriaapp.ui.components.comunes

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cl.duoc.pizzeriaapp.ui.components.animaciones.FadeVisible

// Fila de chips de selección múltiple con desplazamiento horizontal (no se corta en teléfonos)
// "Todos" queda marcado cuando no hay ninguna opción elegida
@Composable
fun <T> FilaChipsFiltro(
    opciones: List<T>,
    seleccionados: Set<T>,
    texto: (T) -> String,
    onAlternar: (T) -> Unit,
    onTodos: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ChipFiltro(texto = "Todos", seleccionado = seleccionados.isEmpty(), onClick = onTodos)
        opciones.forEach { opcion ->
            ChipFiltro(texto = texto(opcion), seleccionado = opcion in seleccionados, onClick = { onAlternar(opcion) })
        }
    }
}

// Chip con check al estar marcado (el ícono refuerza el estado además del color)
@Composable
fun ChipFiltro(texto: String, seleccionado: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = seleccionado,
        onClick = onClick,
        label = { Text(texto) },
        leadingIcon = if (seleccionado) {
            { Icon(imageVector = Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) }
        } else null
    )
}

// Cantidad mostrada y botón para quitar los filtros (aparece con Fade In solo si hay filtros activos)
@Composable
fun ResumenFiltro(
    mostrados: Int,
    total: Int,
    filtroActivo: Boolean,
    onLimpiar: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "Mostrando $mostrados de $total",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        FadeVisible(visible = filtroActivo) {
            TextButton(onClick = onLimpiar) { Text("Limpiar filtros") }
        }
    }
}

// Estado vacío: ningún registro coincide con la búsqueda o los filtros
@Composable
fun SinResultados(texto: String, onLimpiar: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = texto, style = MaterialTheme.typography.bodyMedium)
        TextButton(onClick = onLimpiar) { Text("Limpiar filtros") }
    }
}
