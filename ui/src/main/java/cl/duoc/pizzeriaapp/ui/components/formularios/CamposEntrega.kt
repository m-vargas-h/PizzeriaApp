package cl.duoc.pizzeriaapp.ui.components.formularios

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cl.duoc.pizzeriaapp.model.TipoEntrega
import cl.duoc.pizzeriaapp.ui.viewmodel.ValidacionEntrega

// Preferencias de entrega (DRY): las usan el formulario de pedido nuevo y el de edición de entrega
// Tipo con chips (despacho o retiro), hora opcional y notas; los errores vienen de RegistroViewModel
@Composable
fun CamposEntrega(
    tipo: TipoEntrega,
    onTipo: (TipoEntrega) -> Unit,
    horaTexto: String,
    onHora: (String) -> Unit,
    notas: String,
    onNotas: (String) -> Unit,
    validacion: ValidacionEntrega
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = "Entrega", style = MaterialTheme.typography.labelMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TipoEntrega.entries.forEach { opcion ->
                FilterChip(
                    selected = tipo == opcion,
                    onClick = { onTipo(opcion) },
                    label = { Text(opcion.descripcion) }
                )
            }
        }
        validacion.errorEntrega?.let {
            Text(text = it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        OutlinedTextField(
            value = horaTexto,
            onValueChange = onHora,
            label = { Text("Hora de entrega (opcional)") },
            singleLine = true,
            isError = validacion.errorHora != null,
            supportingText = { Text(validacion.errorHora ?: "HH:mm · vacía: lo antes posible") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = notas,
            onValueChange = onNotas,
            label = { Text("Notas (opcional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
