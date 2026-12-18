package cl.duoc.pizzeriaapp.utils

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val FORMATO_FECHA = DateTimeFormatter.ofPattern("dd-MM-yyyy")
private val FORMATO_HORA = DateTimeFormatter.ofPattern("HH:mm")
private val FORMATO_FECHA_HORA = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm")

// Hora en formato 24 h: H:mm o HH:mm (00:00 a 23:59)
private val REGEX_HORA = Regex("^([01]?\\d|2[0-3]):([0-5]\\d)$")

fun formatearFecha(fecha: LocalDate): String = fecha.format(FORMATO_FECHA)

fun formatearHora(hora: LocalTime): String = hora.format(FORMATO_HORA)

fun formatearFechaHora(fechaHora: LocalDateTime): String = fechaHora.format(FORMATO_FECHA_HORA)

// Convierte el texto ingresado en una hora; null si no tiene el formato HH:mm
fun parsearHora(texto: String?): LocalTime? {
    val coincidencia = REGEX_HORA.matchEntire(texto.orEmpty().trim()) ?: return null
    val (horas, minutos) = coincidencia.destructured
    return LocalTime.of(horas.toInt(), minutos.toInt())
}
