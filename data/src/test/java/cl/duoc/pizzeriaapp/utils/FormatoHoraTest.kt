package cl.duoc.pizzeriaapp.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalTime

// Hora de entrega ingresada como texto (módulo :utils)
class FormatoHoraTest {

    @Test
    fun `acepta horas validas en formato de 24 horas`() {
        assertEquals(LocalTime.of(20, 30), parsearHora("20:30"))
        assertEquals(LocalTime.of(9, 5), parsearHora(" 9:05 "))
        assertEquals(LocalTime.of(0, 0), parsearHora("00:00"))
    }

    @Test
    fun `rechaza horas fuera de rango o mal escritas`() {
        assertNull(parsearHora("24:00"))
        assertNull(parsearHora("20:60"))
        assertNull(parsearHora("2030"))
        assertNull(parsearHora("ocho"))
        assertNull(parsearHora(""))
    }

    @Test
    fun `formatea con dos digitos`() {
        assertEquals("09:05", formatearHora(LocalTime.of(9, 5)))
    }
}
