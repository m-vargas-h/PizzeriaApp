package cl.duoc.pizzeriaapp.persistencia

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import cl.duoc.pizzeriaapp.model.Rol
import cl.duoc.pizzeriaapp.model.Sesion

// Tabla usuarios: correo único; la contraseña y el código de recuperación se guardan solo como hash
// Room guarda el enum Rol como texto (su nombre)
@Entity(tableName = "usuarios", indices = [Index(value = ["correo"], unique = true)])
data class UsuarioEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val correo: String,
    val hashContrasena: String,
    val salt: String,
    val rol: Rol,
    val idCliente: Int? = null,
    // Bloqueo temporal tras varios intentos fallidos
    val intentosFallidos: Int = 0,
    val bloqueadoHasta: Long = 0L,
    // Recuperación de contraseña: hash del código y momento en que vence
    val hashCodigo: String? = null,
    val codigoVenceEn: Long = 0L
) {
    fun aSesion(): Sesion = Sesion(id, nombre, correo, rol, idCliente)
}
