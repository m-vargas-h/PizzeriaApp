package cl.duoc.pizzeriaapp.componentes.notifications

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import cl.duoc.pizzeriaapp.R
import cl.duoc.pizzeriaapp.seguridad.EnviadorCodigo

// Simula el envío del código de recuperación por correo con una notificación local
// No abre ninguna pantalla al tocarla: el usuario aún no tiene sesión
class EnviadorCodigoNotificacion(context: Context) : EnviadorCodigo {

    private val context = context.applicationContext

    @SuppressLint("MissingPermission") // el permiso se verifica con tienePermiso()
    override fun enviar(correo: String, nombre: String, codigo: String, minutosVigencia: Int) {
        crearCanal()
        if (!NotificacionesPedido.tienePermiso(context)) {
            Log.w(TAG, "Sin permiso de notificaciones: no se pudo mostrar el código")
            return
        }
        val texto = "Hola $nombre, tu código para restablecer la contraseña de $correo es $codigo. " +
            "Vence en $minutosVigencia minutos."
        val notificacion = NotificationCompat.Builder(context, CANAL_CUENTA)
            .setSmallIcon(R.drawable.ic_notificacion)
            .setContentTitle("Código de recuperación: $codigo")
            .setContentText(texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(ID_NOTIFICACION, notificacion)
    }

    private fun crearCanal() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CANAL_CUENTA, "Seguridad de la cuenta", NotificationManager.IMPORTANCE_HIGH)
                .apply { description = "Códigos para restablecer la contraseña" }
        )
    }

    companion object {
        private const val TAG = "EnviadorCodigo"
        private const val CANAL_CUENTA = "cuenta"
        private const val ID_NOTIFICACION = 900
    }
}
