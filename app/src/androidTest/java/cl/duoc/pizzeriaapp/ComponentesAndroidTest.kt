package cl.duoc.pizzeriaapp

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PermissionInfo
import android.net.ConnectivityManager
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import cl.duoc.pizzeriaapp.componentes.intents.CompartirPedido
import cl.duoc.pizzeriaapp.componentes.receivers.ConnectivityReceiver
import cl.duoc.pizzeriaapp.componentes.receivers.PedidoActualizadoReceiver
import cl.duoc.pizzeriaapp.componentes.providers.PedidosContract
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

// Componentes de Android declarados en el manifest: Content Provider, intent filter y Broadcast Receivers
// Las pruebas corren dentro del proceso de la app: tienen acceso al provider (la misma app no necesita el permiso)
@RunWith(AndroidJUnit4::class)
class ComponentesAndroidTest {

    private val contexto: Context = ApplicationProvider.getApplicationContext()
    private val resolver = contexto.contentResolver

    // --- Content Provider ---

    @Test
    fun providerEntregaLosPedidosConLasColumnasDelContrato() {
        val cursor = resolver.query(PedidosContract.CONTENT_URI, null, null, null, null)
        assertNotNull(cursor)
        cursor!!.use {
            assertArrayEquals(PedidosContract.COLUMNAS, it.columnNames)
            assertTrue(it.count >= 4)
        }
    }

    @Test
    fun providerEntregaUnPedidoPorSuUriConLasColumnasPedidas() {
        val uri = ContentUris.withAppendedId(PedidosContract.CONTENT_URI, 1001L)
        resolver.query(uri, arrayOf(PedidosContract.ID, PedidosContract.CLIENTE), null, null, null)!!.use {
            assertEquals(1, it.count)
            it.moveToFirst()
            assertEquals(1001L, it.getLong(0))
            assertEquals("Juan Pérez", it.getString(1))
        }
    }

    @Test
    fun providerInformaElTipoMimeYEsDeSoloLectura() {
        assertEquals(PedidosContract.TIPO_LISTA, resolver.getType(PedidosContract.CONTENT_URI))
        assertEquals(
            PedidosContract.TIPO_ITEM,
            resolver.getType(ContentUris.withAppendedId(PedidosContract.CONTENT_URI, 1001L))
        )
        assertThrows(UnsupportedOperationException::class.java) {
            resolver.insert(PedidosContract.CONTENT_URI, ContentValues())
        }
    }

    @Suppress("DEPRECATION")
    @Test
    fun providerExportadoExigePermisoSignatureParaLeer() {
        val provider = contexto.packageManager.resolveContentProvider(PedidosContract.AUTHORITY, 0)
        assertNotNull(provider)
        assertTrue(provider!!.exported)
        assertEquals(PedidosContract.PERMISO_LECTURA, provider.readPermission)

        val permiso = contexto.packageManager.getPermissionInfo(PedidosContract.PERMISO_LECTURA, 0)
        assertEquals(PermissionInfo.PROTECTION_SIGNATURE, permiso.protectionLevel and PermissionInfo.PROTECTION_MASK_BASE)
    }

    // --- Intent filter del enlace de confirmación ---

    @Suppress("DEPRECATION")
    @Test
    fun enlaceDeConfirmacionSeResuelveAConfirmacionPedidoActivity() {
        val intent = Intent(Intent.ACTION_VIEW, CompartirPedido.enlace(1002L))
            .addCategory(Intent.CATEGORY_BROWSABLE)
            .setPackage(contexto.packageName)
        val actividades = contexto.packageManager.queryIntentActivities(intent, 0)
        assertEquals(ConfirmacionPedidoActivity::class.java.name, actividades.single().activityInfo.name)
    }

    @Test
    fun idDesdeEnlaceSoloAceptaEnlacesDePedidos() {
        assertEquals(1002L, CompartirPedido.idDesdeEnlace(Uri.parse("pizzeriaapp://pedido/1002")))
        assertNull(CompartirPedido.idDesdeEnlace(Uri.parse("pizzeriaapp://pedido/abc")))
        assertNull(CompartirPedido.idDesdeEnlace(Uri.parse("https://pedido/1002")))
        assertNull(CompartirPedido.idDesdeEnlace(null))
    }

    // --- Broadcast Receivers ---

    @Test
    fun pedidoActualizadoReceiverRecibeElBroadcastDeLaApp() {
        val recibido = CountDownLatch(1)
        val receiver = PedidoActualizadoReceiver(onPedidoActualizado = { recibido.countDown() })
        ContextCompat.registerReceiver(
            contexto, receiver, PedidoActualizadoReceiver.filtro(), ContextCompat.RECEIVER_NOT_EXPORTED
        )
        try {
            PedidoActualizadoReceiver.enviar(contexto)
            assertTrue(recibido.await(5, TimeUnit.SECONDS))
        } finally {
            contexto.unregisterReceiver(receiver)
        }
    }

    // El cambio real de Wi-Fi se prueba en el emulador (adb shell svc wifi disable / enable)
    @Suppress("DEPRECATION")
    @Test
    fun connectivityReceiverFiltraLosCambiosDeConectividad() {
        assertTrue(ConnectivityReceiver.filtro().hasAction(ConnectivityManager.CONNECTIVITY_ACTION))
    }
}
