package cl.duoc.pizzeriaapp.componentes.notifications

import android.Manifest
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts

// Registra el lanzador del permiso POST_NOTIFICATIONS (Android 13+) y devuelve la función que lo pide
// Se llama al declarar la propiedad de la Activity (antes de onCreate, como exige registerForActivityResult)
// Si se rechaza, la app funciona igual pero sin avisos
fun ComponentActivity.registrarPermisoNotificaciones(): () -> Unit {
    val lanzador = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }
    return {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !NotificacionesPedido.tienePermiso(this)) {
            lanzador.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
