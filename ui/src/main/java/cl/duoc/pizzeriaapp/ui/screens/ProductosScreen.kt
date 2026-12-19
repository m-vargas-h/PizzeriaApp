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
import androidx.compose.runtime.remember
import java.time.LocalDate
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.duoc.pizzeriaapp.model.CategoriaProducto
import cl.duoc.pizzeriaapp.model.Combo
import cl.duoc.pizzeriaapp.model.PeriodoPromocion
import cl.duoc.pizzeriaapp.model.Producto
import cl.duoc.pizzeriaapp.ui.components.comunes.BarraBusqueda
import cl.duoc.pizzeriaapp.ui.components.comunes.ChipFiltro
import cl.duoc.pizzeriaapp.ui.components.comunes.FilaChipsFiltro
import cl.duoc.pizzeriaapp.ui.components.comunes.ResumenFiltro
import cl.duoc.pizzeriaapp.ui.components.comunes.Selector
import cl.duoc.pizzeriaapp.ui.components.comunes.SinResultados
import cl.duoc.pizzeriaapp.ui.components.comunes.TituloSeccion
import cl.duoc.pizzeriaapp.ui.viewmodel.FiltroProductos
import cl.duoc.pizzeriaapp.ui.viewmodel.OrdenProductos
import cl.duoc.pizzeriaapp.ui.viewmodel.ProductoConsulta
import cl.duoc.pizzeriaapp.ui.viewmodel.agruparPorCategoria
import cl.duoc.pizzeriaapp.ui.viewmodel.alternar
import cl.duoc.pizzeriaapp.ui.viewmodel.filtrarProductos
import cl.duoc.pizzeriaapp.utils.formatearPesos

// Catálogo de productos (lo entrega ConsultaViewModel): menú del día organizado por categorías,
// con búsqueda, filtro por categoría y por promoción, y orden por precio o nombre
@Composable
fun ProductosScreen(
    productos: List<ProductoConsulta>,
    modifier: Modifier = Modifier,
    filtro: FiltroProductos = FiltroProductos(),
    onCambiarFiltro: (FiltroProductos) -> Unit = {}
) {
    // remember: se agrupa de nuevo solo cuando cambian el catálogo o el filtro
    val visibles = remember(productos, filtro) { filtrarProductos(productos, filtro) }
    val grupos = remember(visibles) { agruparPorCategoria(visibles) }
    // Promoción vigente hoy: su nombre se muestra en los productos que participan
    val promocionHoy = remember { PeriodoPromocion.vigente(LocalDate.now()) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item { TituloSeccion("Menú del día") }
        item {
            ControlesProductos(filtro = filtro, onCambiar = onCambiarFiltro, mostrados = visibles.size, total = productos.size)
        }
        if (visibles.isEmpty() && productos.isNotEmpty()) {
            item {
                SinResultados(texto = "Ningún producto coincide con la búsqueda", onLimpiar = { onCambiarFiltro(filtro.limpio()) })
            }
        }
        // Organización por categorías: un encabezado por categoría y sus productos debajo
        grupos.forEach { (categoria, productosCategoria) ->
            item(key = "categoria_${categoria.name}", contentType = "categoria") {
                EncabezadoCategoria(categoria, productosCategoria.size, Modifier.animateItem())
            }
            items(productosCategoria, key = { "producto_${it.producto.nombre}" }, contentType = { "producto" }) { item ->
                TarjetaProducto(item.producto, item.aplicaPromocion, promocionHoy?.let { "${it.nombre} (-${it.porcentaje}%)" }, Modifier.animateItem())
            }
        }
    }
}

// Búsqueda por nombre, categorías, solo promocionables y orden
@Composable
private fun ControlesProductos(
    filtro: FiltroProductos,
    onCambiar: (FiltroProductos) -> Unit,
    mostrados: Int,
    total: Int
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BarraBusqueda(
            texto = filtro.texto,
            onCambiar = { onCambiar(filtro.copy(texto = it)) },
            etiqueta = "Buscar productos"
        )
        FilaChipsFiltro(
            opciones = CategoriaProducto.entries,
            seleccionados = filtro.categorias,
            texto = { it.descripcion },
            onAlternar = { onCambiar(filtro.copy(categorias = filtro.categorias.alternar(it))) },
            onTodos = { onCambiar(filtro.copy(categorias = emptySet())) }
        )
        ChipFiltro(
            texto = "Solo en promoción",
            seleccionado = filtro.soloPromocion,
            onClick = { onCambiar(filtro.copy(soloPromocion = !filtro.soloPromocion)) }
        )
        Selector(
            etiqueta = "Ordenar por",
            seleccionado = filtro.orden,
            opciones = OrdenProductos.entries,
            texto = { it.descripcion },
            onSeleccionar = { onCambiar(filtro.copy(orden = it)) }
        )
        ResumenFiltro(mostrados = mostrados, total = total, filtroActivo = filtro.activo, onLimpiar = { onCambiar(filtro.limpio()) })
    }
}

@Composable
private fun EncabezadoCategoria(categoria: CategoriaProducto, cantidad: Int, modifier: Modifier = Modifier) {
    Text(
        text = "${categoria.descripcion} ($cantidad)",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(top = 8.dp)
    )
}

@Composable
private fun TarjetaProducto(producto: Producto, aplicaPromocion: Boolean, promocion: String?, modifier: Modifier = Modifier) {
    Card(modifier = modifier.fillMaxWidth()) {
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
                    text = promocion?.let { "★ Aplica $it" } ?: "★ Participa en promociones",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
