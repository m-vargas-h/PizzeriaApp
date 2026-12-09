package cl.duoc.pizzeriaapp.componentes

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities

// Broadcast Receiver de evento del sistema: cambios de conectividad
// Se registra en tiempo de ejecución (PizzeriaActivity.onStart) porque desde Android 7 este evento
// ya no llega a receivers declarados en el manifest
// Al pasar de "sin Wi-Fi" a "con Wi-Fi" se sincronizan los pedidos
class ConnectivityReceiver(private val onWifiConectado: () -> Unit) : BroadcastReceiver() {

    // Último estado conocido: solo se avisa en el cambio a Wi-Fi, no en cada evento de red
    private var wifiConectado = false

    override fun onReceive(context: Context, intent: Intent) {
        @Suppress("DEPRECATION")
        if (intent.action != ConnectivityManager.CONNECTIVITY_ACTION) return

        val conectadoAhora = estaEnWifi(context)
        // isInitialStickyBroadcast: al registrarse, el sistema entrega el estado actual; solo se guarda, sin alerta
        val pasoAWifi = !isInitialStickyBroadcast && conectadoAhora && !wifiConectado
        wifiConectado = conectadoAhora
        if (pasoAWifi) onWifiConectado()
    }

    // Requiere ACCESS_NETWORK_STATE
    private fun estaEnWifi(context: Context): Boolean {
        val connectivityManager = context.getSystemService(ConnectivityManager::class.java)
        val capacidades = connectivityManager.getNetworkCapabilities(connectivityManager.activeNetwork) ?: return false
        return capacidades.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }

    companion object {
        // Intent Filter: el receiver solo escucha cambios de conectividad
        @Suppress("DEPRECATION")
        fun filtro() = IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION)
    }
}
