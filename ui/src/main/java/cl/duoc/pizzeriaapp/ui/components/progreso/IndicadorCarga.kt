package cl.duoc.pizzeriaapp.ui.components.progreso

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

// Notificación de progreso de pantalla completa: se usa en la carga inicial, cuando aún no hay datos que mostrar
@Composable
fun CargaPantallaCompleta(mensaje: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator()
        // Spacer: separa el indicador del texto para mejorar la legibilidad
        Spacer(modifier = Modifier.height(16.dp))
        Text(text = mensaje, style = MaterialTheme.typography.bodyLarge)
    }
}

// Notificación de progreso bajo la barra superior: se usa cuando ya hay datos en pantalla
// (generar resumen, registrar cliente, procesar pedido) para no tapar el contenido
@Composable
fun BarraProgreso(mensaje: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.secondaryContainer
    ) {
        Column {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            Text(
                text = mensaje,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )
        }
    }
}
