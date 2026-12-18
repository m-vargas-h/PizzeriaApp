package cl.duoc.pizzeriaapp.persistencia

import android.content.Context
import androidx.core.content.edit
import cl.duoc.pizzeriaapp.model.Rol
import cl.duoc.pizzeriaapp.model.Sesion

// Sesión activa en SharedPreferences privadas (MODE_PRIVATE: ninguna otra app puede leerlas)
// Solo datos de identificación: la contraseña nunca sale de la tabla usuarios
class AlmacenSesion(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE)

    fun guardar(sesion: Sesion) = prefs.edit {
        putLong(ID, sesion.idUsuario)
        putString(NOMBRE, sesion.nombre)
        putString(CORREO, sesion.correo)
        putString(ROL, sesion.rol.name)
        putInt(ID_CLIENTE, sesion.idCliente ?: SIN_CLIENTE)
    }

    // Si los datos guardados están incompletos o el rol no existe, se considera que no hay sesión
    fun leer(): Sesion? {
        val id = prefs.getLong(ID, SIN_SESION)
        if (id == SIN_SESION) return null
        val rol = Rol.entries.firstOrNull { it.name == prefs.getString(ROL, null) } ?: return null
        return Sesion(
            idUsuario = id,
            nombre = prefs.getString(NOMBRE, null).orEmpty(),
            correo = prefs.getString(CORREO, null).orEmpty(),
            rol = rol,
            idCliente = prefs.getInt(ID_CLIENTE, SIN_CLIENTE).takeIf { it != SIN_CLIENTE }
        )
    }

    fun borrar() = prefs.edit { clear() }

    companion object {
        private const val ARCHIVO = "sesion_pizzeria"
        private const val ID = "id_usuario"
        private const val NOMBRE = "nombre"
        private const val CORREO = "correo"
        private const val ROL = "rol"
        private const val ID_CLIENTE = "id_cliente"
        private const val SIN_SESION = -1L
        private const val SIN_CLIENTE = -1
    }
}
