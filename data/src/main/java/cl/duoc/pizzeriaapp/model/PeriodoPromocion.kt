package cl.duoc.pizzeriaapp.model

import java.time.LocalDate

// Promoción con su periodo de vigencia: los pedidos con fecha dentro del rango reciben el descuento
data class Promocion(
    val nombre: String,
    val porcentaje: Int,
    val inicio: LocalDate,
    val fin: LocalDate
) {
    // Range de fechas creado con el operador ..
    val rango: ClosedRange<LocalDate> get() = inicio..fin

    fun estaVigente(fecha: LocalDate): Boolean = fecha in rango
}

// Calendario de promociones (los periodos no se superponen)
object PeriodoPromocion {
    val NOVIEMBRE = Promocion("Promo Noviembre", 15, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30))
    val NAVIDAD = Promocion("Promo Navidad", 20, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31))

    val PROMOCIONES: List<Promocion> = listOf(NOVIEMBRE, NAVIDAD)

    // Promoción que corresponde a una fecha (null si no hay ninguna)
    fun vigente(fecha: LocalDate): Promocion? = PROMOCIONES.firstOrNull { it.estaVigente(fecha) }

    fun estaVigente(fecha: LocalDate): Boolean = vigente(fecha) != null

    // Promociones que aún no comienzan, la más cercana primero
    fun proximas(fecha: LocalDate): List<Promocion> =
        PROMOCIONES.filter { it.inicio.isAfter(fecha) }.sortedBy { it.inicio }
}
