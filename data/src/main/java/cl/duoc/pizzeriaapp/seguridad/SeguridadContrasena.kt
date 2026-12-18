package cl.duoc.pizzeriaapp.seguridad

import java.security.MessageDigest
import java.security.SecureRandom

// Seguridad de contraseñas: nunca se guarda el texto, solo hash SHA-256 con salt aleatorio
// Se itera el hash para que probar contraseñas por fuerza bruta sea lento
object SeguridadContrasena {

    const val LARGO_MINIMO = 8
    const val LARGO_CODIGO = 6
    private const val ITERACIONES = 10_000
    private const val BYTES_SALT = 16
    private val random = SecureRandom()

    // Salt distinto por usuario: dos contraseñas iguales producen hashes distintos
    fun generarSalt(): String = ByteArray(BYTES_SALT).also { random.nextBytes(it) }.aHex()

    fun hash(texto: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        var resultado = (salt + texto).toByteArray(Charsets.UTF_8)
        repeat(ITERACIONES) { resultado = digest.digest(resultado) }
        return resultado.aHex()
    }

    // MessageDigest.isEqual compara en tiempo constante (no revela cuántos caracteres coinciden)
    fun coincide(texto: String, salt: String, hashGuardado: String): Boolean =
        MessageDigest.isEqual(hash(texto, salt).toByteArray(), hashGuardado.toByteArray())

    // Política mínima: 8 caracteres, al menos una letra y un número
    fun esSegura(contrasena: String): Boolean =
        contrasena.length >= LARGO_MINIMO && contrasena.any { it.isLetter() } && contrasena.any { it.isDigit() }

    // Código de recuperación de 6 dígitos (100000 a 999999)
    fun generarCodigo(): String = (random.nextInt(900_000) + 100_000).toString()

    fun esCodigoValido(codigo: String): Boolean = codigo.length == LARGO_CODIGO && codigo.all { it.isDigit() }

    private fun ByteArray.aHex(): String = joinToString("") { "%02x".format(it) }
}
