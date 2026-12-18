package cl.duoc.pizzeriaapp.ui.components.comunes

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable

// Diálogo de confirmación reutilizable (DRY): cancelar pedido, eliminar pedido y eliminar cliente
// Las acciones que no se pueden deshacer siempre pasan por aquí
@Composable
fun DialogoConfirmacion(
    titulo: String,
    texto: String,
    textoConfirmar: String,
    onConfirmar: () -> Unit,
    onCerrar: () -> Unit,
    textoVolver: String = "Volver"
) {
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text(titulo) },
        text = { Text(texto) },
        confirmButton = {
            TextButton(onClick = {
                onConfirmar()
                onCerrar()
            }) { Text(textoConfirmar) }
        },
        dismissButton = {
            TextButton(onClick = onCerrar) { Text(textoVolver) }
        }
    )
}
