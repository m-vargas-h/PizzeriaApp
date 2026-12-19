package cl.duoc.pizzeriaapp.componentes.providers

import android.content.ContentProvider
import android.content.ContentUris
import android.content.ContentValues
import android.content.UriMatcher
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import cl.duoc.pizzeriaapp.PizzeriaApplication
import cl.duoc.pizzeriaapp.model.Pedido
import kotlinx.coroutines.runBlocking

// Content Provider de solo lectura: comparte los pedidos de la jornada con otras apps (gestión externa)
// Lee del mismo PedidoRepository que usa la app (AppContainer), así no hay una segunda copia de los datos
// MatrixCursor: cursor armado en memoria con las columnas de PedidosContract
class PedidosProvider : ContentProvider() {

    private val pedidoRepository by lazy {
        (contexto().applicationContext as PizzeriaApplication).container.pedidoRepository
    }

    // Los datos ya existen en AppContainer: no hay base de datos que abrir
    override fun onCreate(): Boolean = true

    // selection y sortOrder no se usan: la lista sale en el orden de registro de la jornada
    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor {
        // query es síncrono: runBlocking espera al repositorio (corre en un hilo del sistema, no en el de la UI)
        val pedidos = runBlocking {
            when (uriMatcher.match(uri)) {
                PEDIDOS -> pedidoRepository.obtenerPedidos()
                PEDIDO_ID -> listOfNotNull(pedidoRepository.obtenerPedido(ContentUris.parseId(uri)))
                else -> throw IllegalArgumentException("URI no soportada: $uri")
            }
        }
        val columnas = projection ?: PedidosContract.COLUMNAS
        require(columnas.all { it in PedidosContract.COLUMNAS }) { "Columna desconocida en ${columnas.joinToString()}" }

        val cursor = MatrixCursor(columnas)
        pedidos.forEach { pedido ->
            val valores = valoresDe(pedido)
            cursor.addRow(columnas.map { valores[it] })
        }
        // Quien observe esta URI recibe el aviso cuando se llama a notifyChange (EntregaService)
        cursor.setNotificationUri(contexto().contentResolver, uri)
        return cursor
    }

    // ContentProvider.requireContext() existe desde API 30 (minSdk 24): se valida el context con un mensaje claro
    private fun contexto() = checkNotNull(context) { "PedidosProvider sin context: aún no se ha creado" }

    // Tipo MIME según la URI: lista de pedidos o un pedido
    override fun getType(uri: Uri): String = when (uriMatcher.match(uri)) {
        PEDIDOS -> PedidosContract.TIPO_LISTA
        PEDIDO_ID -> PedidosContract.TIPO_ITEM
        else -> throw IllegalArgumentException("URI no soportada: $uri")
    }

    // Solo lectura: los pedidos se crean y modifican desde la app, no desde apps externas
    override fun insert(uri: Uri, values: ContentValues?): Uri =
        throw UnsupportedOperationException(SOLO_LECTURA)

    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int =
        throw UnsupportedOperationException(SOLO_LECTURA)

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int =
        throw UnsupportedOperationException(SOLO_LECTURA)

    private fun valoresDe(pedido: Pedido): Map<String, Any?> = mapOf(
        PedidosContract.ID to pedido.idPedido,
        PedidosContract.CLIENTE to pedido.cliente.nombre,
        PedidosContract.CORREO to pedido.cliente.correo,
        PedidosContract.ESTADO to pedido.estado.descripcion,
        PedidosContract.PRODUCTOS to pedido.detalleProductos(),
        PedidosContract.TOTAL to pedido.total,
        PedidosContract.REPARTIDOR to pedido.repartidor?.nombre,
        PedidosContract.FECHA to pedido.fecha.toString()
    )

    companion object {
        private const val PEDIDOS = 1
        private const val PEDIDO_ID = 2
        private const val SOLO_LECTURA = "PedidosProvider es de solo lectura"

        // UriMatcher: traduce cada URI a la operación que corresponde
        private val uriMatcher = UriMatcher(UriMatcher.NO_MATCH).apply {
            addURI(PedidosContract.AUTHORITY, PedidosContract.RUTA_PEDIDOS, PEDIDOS)
            addURI(PedidosContract.AUTHORITY, "${PedidosContract.RUTA_PEDIDOS}/#", PEDIDO_ID)
        }
    }
}
