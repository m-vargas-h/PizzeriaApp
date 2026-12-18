package cl.duoc.pizzeriaapp.ui.components.tarjetas

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.duoc.pizzeriaapp.model.PeriodoPromocion
import cl.duoc.pizzeriaapp.utils.formatearFecha
import java.time.LocalDate

// Promoción del calendario (PeriodoPromocion): la vigente hoy o, si no hay, la próxima
// La usan Inicio (personal) y el portal del cliente; sin promociones no muestra nada
@Composable
fun BannerPromocion(modifier: Modifier = Modifier, hoy: LocalDate = LocalDate.now()) {
    val vigente = PeriodoPromocion.vigente(hoy)
    val promocion = vigente ?: PeriodoPromocion.proximas(hoy).firstOrNull() ?: return
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = if (vigente != null) "★ ${promocion.nombre} vigente" else "Próximamente: ${promocion.nombre}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${promocion.porcentaje}% de descuento en pizzas y combos del " +
                    "${formatearFecha(promocion.inicio)} al ${formatearFecha(promocion.fin)}",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
