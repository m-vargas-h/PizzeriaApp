package cl.duoc.pizzeriaapp.seguridad

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SeguridadContrasenaTest {

    @Test
    fun mismaContrasenaYSalt_generanElMismoHash() {
        val salt = SeguridadContrasena.generarSalt()
        assertEquals(SeguridadContrasena.hash("Pizza2026", salt), SeguridadContrasena.hash("Pizza2026", salt))
    }

    @Test
    fun saltDistinto_generaHashDistinto() {
        val hash1 = SeguridadContrasena.hash("Pizza2026", SeguridadContrasena.generarSalt())
        val hash2 = SeguridadContrasena.hash("Pizza2026", SeguridadContrasena.generarSalt())
        assertNotEquals(hash1, hash2)
    }

    @Test
    fun elHashNoContieneLaContrasena() {
        val hash = SeguridadContrasena.hash("Pizza2026", SeguridadContrasena.generarSalt())
        assertFalse(hash.contains("Pizza2026"))
    }

    @Test
    fun coincide_soloConLaContrasenaCorrecta() {
        val salt = SeguridadContrasena.generarSalt()
        val hash = SeguridadContrasena.hash("Pizza2026", salt)
        assertTrue(SeguridadContrasena.coincide("Pizza2026", salt, hash))
        assertFalse(SeguridadContrasena.coincide("pizza2026", salt, hash))
    }

    @Test
    fun politica_exigeLargoLetrasYNumeros() {
        assertTrue(SeguridadContrasena.esSegura("Pizza2026"))
        assertFalse(SeguridadContrasena.esSegura("Piz26"))        // corta
        assertFalse(SeguridadContrasena.esSegura("PizzaPizza"))   // sin números
        assertFalse(SeguridadContrasena.esSegura("20262026"))     // sin letras
    }

    @Test
    fun codigoGenerado_tieneSeisDigitos() {
        repeat(50) { assertTrue(SeguridadContrasena.esCodigoValido(SeguridadContrasena.generarCodigo())) }
        assertFalse(SeguridadContrasena.esCodigoValido("12a456"))
    }
}
