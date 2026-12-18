package cl.duoc.pizzeriaapp.componentes.providers

import android.net.Uri
import android.provider.BaseColumns

// Contrato del Content Provider: autoridad, URIs, tipos MIME, permiso y columnas que ven las apps externas
object PedidosContract {

    // Autoridad única del proveedor (debe coincidir con android:authorities del manifest)
    const val AUTHORITY = "cl.duoc.pizzeriaapp.provider"
    const val RUTA_PEDIDOS = "pedidos"

    // content://cl.duoc.pizzeriaapp.provider/pedidos (lista) · .../pedidos/1002 (un pedido)
    val CONTENT_URI: Uri = Uri.parse("content://$AUTHORITY/$RUTA_PEDIDOS")

    // Permiso que debe declarar (uses-permission) una app externa para leer los pedidos
    const val PERMISO_LECTURA = "cl.duoc.pizzeriaapp.permission.LEER_PEDIDOS"

    const val TIPO_LISTA = "vnd.android.cursor.dir/vnd.$AUTHORITY.$RUTA_PEDIDOS"
    const val TIPO_ITEM = "vnd.android.cursor.item/vnd.$AUTHORITY.$RUTA_PEDIDOS"

    // Columnas del cursor
    const val ID = BaseColumns._ID
    const val CLIENTE = "cliente"
    const val CORREO = "correo"
    const val ESTADO = "estado"
    const val PRODUCTOS = "productos"
    const val TOTAL = "total"
    const val REPARTIDOR = "repartidor"
    const val FECHA = "fecha"

    val COLUMNAS = arrayOf(ID, CLIENTE, CORREO, ESTADO, PRODUCTOS, TOTAL, REPARTIDOR, FECHA)
}
