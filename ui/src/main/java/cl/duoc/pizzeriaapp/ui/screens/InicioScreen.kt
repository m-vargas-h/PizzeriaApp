package cl.duoc.pizzeriaapp.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import cl.duoc.pizzeriaapp.data.EstadoPizzeria
import cl.duoc.pizzeriaapp.model.PeriodoPromocion
import cl.duoc.pizzeriaapp.ui.R
import cl.duoc.pizzeriaapp.ui.components.comunes.Greeting
import cl.duoc.pizzeriaapp.ui.components.tarjetas.LineaTiempo
import cl.duoc.pizzeriaapp.ui.components.tarjetas.ResumenCard
import cl.duoc.pizzeriaapp.ui.navigation.Pantalla
import cl.duoc.pizzeriaapp.utils.formatearFecha

// Desde este ancho (teléfono en horizontal o tablet) Inicio se muestra en dos columnas
private val ANCHO_DOS_COLUMNAS = 600.dp

// Pantalla principal (MainActivity): logotipo, resumen breve de la app, resumen de la jornada,
// botones de navegación hacia las demás Activities y promoción vigente
// BoxWithConstraints: el diseño se adapta al ancho disponible (una o dos columnas)
@Composable
fun InicioScreen(
    estado: EstadoPizzeria,
    onNavegar: (Pantalla) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        if (maxWidth >= ANCHO_DOS_COLUMNAS) {
            InicioDosColumnas(estado = estado, onNavegar = onNavegar)
        } else {
            InicioUnaColumna(estado = estado, onNavegar = onNavegar)
        }
    }
}

// Teléfono en vertical: todo en una columna desplazable
@Composable
private fun InicioUnaColumna(estado: EstadoPizzeria, onNavegar: (Pantalla) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item { Encabezado() }
        item { ResumenCard(estado) }
        item { BotonesNavegacion(onNavegar = onNavegar) }
        item { BannerPromocion() }
        item { ActividadReciente(estado) }
    }
}

// Horizontal o tablet: información a la izquierda, botones de navegación a la derecha
@Composable
private fun InicioDosColumnas(estado: EstadoPizzeria, onNavegar: (Pantalla) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item { Encabezado() }
            item { ResumenCard(estado) }
            item { BannerPromocion() }
            item { ActividadReciente(estado) }
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
        ) {
            Text(text = "¿Qué quieres gestionar?", style = MaterialTheme.typography.titleMedium)
            BotonesNavegacion(onNavegar = onNavegar)
        }
    }
}

// Logotipo (Image con un vector de res/drawable) y texto breve de la aplicación
@Composable
private fun Encabezado() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Image(
            painter = painterResource(R.drawable.logo_pizzeria),
            contentDescription = "Logotipo de la pizzería",
            modifier = Modifier.size(120.dp)
        )
        Greeting()
        Text(
            text = "Gestiona los pedidos, clientes y repartidores de la jornada desde un solo lugar.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

// Un botón por pantalla del menú (menos Inicio): cada uno abre su Activity mediante un intent explícito
@Composable
private fun BotonesNavegacion(onNavegar: (Pantalla) -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Pantalla.entries.filter { it.enMenu && it != Pantalla.INICIO }.forEach { destino ->
            Button(
                onClick = { onNavegar(destino) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = destino.icono,
                    contentDescription = null,
                    modifier = Modifier.size(ButtonDefaults.IconSize)
                )
                Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                Text(text = destino.titulo)
            }
        }
    }
}

// Registro de actividades: las últimas interacciones de la jornada (se actualiza en vivo)
@Composable
private fun ActividadReciente(estado: EstadoPizzeria) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = "Actividad reciente", style = MaterialTheme.typography.titleMedium)
            LineaTiempo(eventos = estado.actividadReciente())
        }
    }
}

// Periodo de promoción vigente (range de fechas de PeriodoPromocion)
@Composable
private fun BannerPromocion() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Text(
            text = "${PeriodoPromocion.NOMBRE}: ${PeriodoPromocion.PORCENTAJE_DESCUENTO}% de descuento en productos " +
                    "promocionables del ${formatearFecha(PeriodoPromocion.INICIO)} al ${formatearFecha(PeriodoPromocion.FIN)}",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(12.dp)
        )
    }
}
