package cl.duoc.pizzeriaapp.ui.components.comunes

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

// Campo de búsqueda de los listados: filtra mientras se escribe; la X borra el texto
@Composable
fun BarraBusqueda(
    texto: String,
    onCambiar: (String) -> Unit,
    etiqueta: String,
    modifier: Modifier = Modifier,
    ayuda: String? = null
) {
    OutlinedTextField(
        value = texto,
        onValueChange = onCambiar,
        label = { Text(etiqueta) },
        leadingIcon = { Icon(imageVector = Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
            if (texto.isNotEmpty()) {
                IconButton(onClick = { onCambiar("") }) {
                    Icon(imageVector = Icons.Filled.Clear, contentDescription = "Borrar búsqueda")
                }
            }
        },
        supportingText = ayuda?.let { { Text(it) } },
        singleLine = true,
        modifier = modifier.fillMaxWidth()
    )
}
