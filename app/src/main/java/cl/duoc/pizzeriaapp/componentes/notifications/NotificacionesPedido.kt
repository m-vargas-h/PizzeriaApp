package cl.duoc.pizzeriaapp.componentes.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.TaskStackBuilder
import androidx.core.content.ContextCompat
import cl.duoc.pizzeriaapp.PedidosActivity
import cl.duoc.pizzeriaapp.R
import cl.duoc.pizzeriaapp.service.Alerta
import cl.duoc.pizzeriaapp.service.TipoAlerta

// Canales y construcción de las notificaciones: entregas (EntregaService) y alertas automáticas (MonitorAlertas)
// Un canal por tipo de aviso: el usuario puede silenciar uno (por ejemplo, promociones) sin perder los demás
object NotificacionesPedido {

    private const val CANAL_ENTREGAS = "entregas"
    private const val CANAL_SERVICIO = "servicio_entregas"
    private const val CANAL_ALERTAS = "alertas_personal"
    private const val CANAL_PROMOCIONES = "promociones"

    // Desde Android 8 (API 26) toda notificación necesita un canal; crearlo de nuevo no tiene efecto
    fun crearCanales(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CANAL_ENTREGAS, "Estado de las entregas", NotificationManager.IMPORTANCE_DEFAULT)
                .apply { description = "Avisos al cliente cuando su pedido va en camino o llega" }
        )
        manager.createNotificationChannel(
            NotificationChannel(CANAL_SERVICIO, "Seguimiento en segundo plano", NotificationManager.IMPORTANCE_LOW)
                .apply { description = "Notificación fija mientras el servicio sigue entregas" }
        )
        manager.createNotificationChannel(
            NotificationChannel(CANAL_ALERTAS, "Alertas de pedidos", NotificationManager.IMPORTANCE_HIGH)
                .apply { description = "Recordatorios de entregas programadas y pedidos atrasados o detenidos" }
        )
        manager.createNotificationChannel(
            NotificationChannel(CANAL_PROMOCIONES, "Promociones", NotificationManager.IMPORTANCE_DEFAULT)
                .apply { description = "Promociones especiales para los clientes" }
        )
    }

    // Alerta automática del monitor: canal según a quién va dirigida
    // El id se deriva de la clave: una alerta nueva del mismo pedido reemplaza a la anterior del mismo tipo
    @SuppressLint("MissingPermission") // el permiso se verifica en tienePermiso()
    fun mostrarAlerta(context: Context, alerta: Alerta) {
        if (!tienePermiso(context)) return
        val canal = if (alerta.tipo.paraPersonal) CANAL_ALERTAS else CANAL_PROMOCIONES
        val notificacion = NotificationCompat.Builder(context, canal)
            .setSmallIcon(R.drawable.ic_notificacion)
            .setContentTitle(alerta.titulo)
            .setContentText(alerta.texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(alerta.texto))
            .setSubText(alerta.tipo.descripcion)
            .setPriority(
                if (alerta.tipo == TipoAlerta.PROMOCION_VIGENTE) NotificationCompat.PRIORITY_DEFAULT
                else NotificationCompat.PRIORITY_HIGH
            )
            .setContentIntent(abrirPedidos(context))
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(ID_BASE_ALERTAS + Math.floorMod(alerta.clave.hashCode(), RANGO_IDS_ALERTAS), notificacion)
    }

    // Ids de las alertas: separados de los ids de pedidos (1001...) y del servicio (1)
    private const val ID_BASE_ALERTAS = 100_000
    private const val RANGO_IDS_ALERTAS = 50_000

    // Notificación fija del servicio en primer plano (obligatoria para un foreground service)
    fun servicio(context: Context, entregas: Int): Notification =
        NotificationCompat.Builder(context, CANAL_SERVICIO)
            .setSmallIcon(R.drawable.ic_notificacion)
            .setContentTitle("Seguimiento de entregas")
            .setContentText("Pedidos en camino: $entregas")
            .setContentIntent(abrirPedidos(context))
            .setOngoing(true)
            .setSilent(true)
            .build()

    // Aviso al cliente; sin el permiso POST_NOTIFICATIONS (Android 13+) no se muestra
    @SuppressLint("MissingPermission") // el permiso se verifica en tienePermiso()
    fun mostrar(context: Context, id: Int, titulo: String, texto: String) {
        if (!tienePermiso(context)) return
        val notificacion = NotificationCompat.Builder(context, CANAL_ENTREGAS)
            .setSmallIcon(R.drawable.ic_notificacion)
            .setContentTitle(titulo)
            .setContentText(texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
            .setContentIntent(abrirPedidos(context))
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(id, notificacion)
    }

    fun tienePermiso(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    // Al tocar la notificación se abre PedidosActivity con MainActivity debajo (parentActivityName del manifest)
    private fun abrirPedidos(context: Context): PendingIntent? =
        TaskStackBuilder.create(context)
            .addNextIntentWithParentStack(Intent(context, PedidosActivity::class.java))
            .getPendingIntent(0, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
}
