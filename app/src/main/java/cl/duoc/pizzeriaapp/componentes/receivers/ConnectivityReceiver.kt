package cl.duoc.pizzeriaapp.componentes.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.NetworkInfo
import android.net.wifi.WifiManager
import android.util.Log
import androidx.core.content.IntentCompat

// Broadcast Receiver de eventos del sistema: cambios de conectividad y de conexión Wi-Fi
// Se registra en tiempo de ejecución (PizzeriaActivity.onStart) porque desde Android 7 estos eventos
// ya no llegan a receivers declarados en el manifest
// Al pasar de "sin Wi-Fi" a "con Wi-Fi" se sincronizan los pedidos
class ConnectivityReceiver(private val onWifiConectado: () -> Unit) : BroadcastReceiver() {

    // Último estado conocido: solo se avisa en el cambio a Wi-Fi, no en cada evento de red
    private var wifiConectado = false

    @Suppress("DEPRECATION")
    override fun onReceive(context: Context, intent: Intent) {
        val conectadoAhora = when (intent.action) {
            // Evento propio del Wi-Fi: trae el estado de la conexión
            WifiManager.NETWORK_STATE_CHANGED_ACTION ->
                IntentCompat.getParcelableExtra(intent, WifiManager.EXTRA_NETWORK_INFO, NetworkInfo::class.java)
                    ?.isConnected ?: hayWifi(context)
            ConnectivityManager.CONNECTIVITY_ACTION -> hayWifi(context)
            else -> return
        }
        Log.d(TAG, "${intent.action} · wifi=$conectadoAhora · inicial=$isInitialStickyBroadcast")

        // isInitialStickyBroadcast: al registrarse, el sistema entrega el estado actual; solo se guarda, sin alerta
        val pasoAWifi = !isInitialStickyBroadcast && conectadoAhora && !wifiConectado
        wifiConectado = conectadoAhora
        if (pasoAWifi) onWifiConectado()
    }

    // Alguna red conectada es Wi-Fi (no solo la activa: mientras el sistema valida el Wi-Fi,
    // la red activa puede seguir siendo la de datos móviles). Requiere ACCESS_NETWORK_STATE
    // Si el sistema no permite consultar la red (SecurityException), se asume que no hay Wi-Fi en vez de cerrar la app
    @Suppress("DEPRECATION")
    private fun hayWifi(context: Context): Boolean = try {
        val connectivityManager = context.getSystemService(ConnectivityManager::class.java)
        connectivityManager?.allNetworks?.any { red ->
            connectivityManager.getNetworkCapabilities(red)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        } ?: false
    } catch (e: SecurityException) {
        Log.w(TAG, "Sin permiso para consultar la red", e)
        false
    }

    companion object {
        private const val TAG = "ConnectivityReceiver"

        // Intent Filter: el receiver escucha cambios de conectividad y de conexión Wi-Fi
        @Suppress("DEPRECATION")
        fun filtro() = IntentFilter().apply {
            addAction(ConnectivityManager.CONNECTIVITY_ACTION)
            addAction(WifiManager.NETWORK_STATE_CHANGED_ACTION)
        }
    }
}
