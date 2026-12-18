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
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.duoc.pizzeriaapp.model.Combo
import cl.duoc.pizzeriaapp.model.PeriodoPromocion
import cl.duoc.pizzeriaapp.model.Producto
import cl.duoc.pizzeriaapp.ui.components.comunes.TituloSeccion
import cl.duoc.pizzeriaapp.ui.viewmodel.ProductoConsulta
import cl.duoc.pizzeriaapp.utils.formatearPesos

// Catálogo de productos (lo entrega ConsultaViewModel): menú del día con precios, combos y productos promocionables
@Composable
fun ProductosScreen(productos: List<ProductoConsulta>, modifier: Modifier = Modifier) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item { TituloSeccion("Menú del día") }
        items(productos) { item -> TarjetaProducto(item.producto, item.aplicaPromocion) }
    }
}

@Composable
private fun TarjetaProducto(producto: Producto, aplicaPromocion: Boolean) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(text = producto.nombre, fontWeight = FontWeight.Bold)
                Text(text = formatearPesos(producto.precio))
            }
            Text(text = producto.categoria.descripcion, style = MaterialTheme.typography.bodySmall)
            if (producto is Combo) {
                Text(
                    text = "Incluye: " + producto.productos.joinToString(", ") { it.nombre },
                    style = MaterialTheme.typography.bodySmall
                )
            }
            // aplicaPromocion viene resuelto desde ConsultaViewModel (@Promocionable)
            if (aplicaPromocion) {
                Text(
                    text = "★ Aplica ${PeriodoPromocion.NOMBRE}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
