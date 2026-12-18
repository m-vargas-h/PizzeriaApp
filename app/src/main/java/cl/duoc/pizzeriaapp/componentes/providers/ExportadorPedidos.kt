package cl.duoc.pizzeriaapp.componentes.providers

import android.content.ContentResolver

// Exporta los pedidos leyendo el Content Provider con ContentResolver (la misma vía que usaría una app externa)
object ExportadorPedidos {

    // CSV separado por ";" con encabezado; debe llamarse fuera del hilo principal
    fun leerComoCsv(resolver: ContentResolver): String {
        val columnas = PedidosContract.COLUMNAS
        val lineas = mutableListOf(columnas.joinToString(";"))
        resolver.query(PedidosContract.CONTENT_URI, columnas, null, null, null)?.use { cursor ->
            while (cursor.moveToNext()) {
                lineas += columnas.indices.joinToString(";") { cursor.getString(it).orEmpty() }
            }
        }
        return lineas.joinToString("\n")
    }
}
