package cl.duoc.pizzeriaapp

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import cl.duoc.pizzeriaapp.ui.navigation.Pantalla

// Punto de entrada (LAUNCHER): pantalla principal con logotipo, resumen y botones hacia las demás Activities
class MainActivity : PizzeriaActivity() {
    override val pantalla = Pantalla.INICIO

    // Si se rechaza el permiso, la app funciona igual pero sin avisos de entrega
    private val permisoNotificaciones =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) pedirPermisoNotificaciones()
    }

    // Android 13+ (API 33): las notificaciones requieren permiso en tiempo de ejecución
    private fun pedirPermisoNotificaciones() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            permisoNotificaciones.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
