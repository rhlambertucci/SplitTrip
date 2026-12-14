package com.rhlambertucci.splittrip.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.GregorianCalendar
import java.util.Locale
import kotlin.math.abs

/**
 * Locale-safe date and BRL currency helpers compatible with Android API 24+.
 */
object TripDateUtil {
    val ptBr: Locale = Locale.forLanguageTag("pt-BR")

    fun formatDecimalForInput(amount: Double): String = String.format(ptBr, "%.2f", amount)

    private val brlSymbols = DecimalFormatSymbols(ptBr).apply {
        groupingSeparator = '.'
        decimalSeparator = ','
    }

    fun todayIso(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date())
    }

    fun formatIsoToBr(iso: String): String {
        val cal = parseIsoCalendar(iso) ?: return iso
        val sdf = SimpleDateFormat("dd/MM/yyyy", ptBr)
        sdf.calendar = cal
        return sdf.format(cal.time)
    }

    fun formatIsoToShortDay(iso: String, dayOffset: Int): String {
        val cal = parseIsoCalendar(iso) ?: return "D${dayOffset + 1}"
        cal.add(Calendar.DAY_OF_MONTH, dayOffset)
        val sdf = SimpleDateFormat("dd/MM", ptBr)
        sdf.calendar = cal
        return sdf.format(cal.time)
    }

    fun formatDateRange(startDateIso: String, totalDays: Int): String {
        val safeDays = maxOf(1, totalDays)
        val start = formatIsoToShortDay(startDateIso, 0)
        if (safeDays == 1) return formatIsoToBr(startDateIso)
        val end = formatIsoToShortDay(startDateIso, safeDays - 1)
        return "$start – $end"
    }

    fun formatMillisToBrDateTime(millis: Long): String {
        val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", ptBr)
        return sdf.format(Date(millis))
    }

    fun parseBrOrIsoToIso(input: String): String? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null
        val isoRegex = Regex("""^(\d{4})-(\d{2})-(\d{2})$""")
        val brRegex = Regex("""^(\d{2})/(\d{2})/(\d{4})$""")

        return when {
            isoRegex.matches(trimmed) -> {
                val cal = parseIsoCalendar(trimmed) ?: return null
                formatCalendarIso(cal)
            }
            brRegex.matches(trimmed) -> {
                val match = brRegex.find(trimmed) ?: return null
                val day = match.groupValues[1].toIntOrNull() ?: return null
                val month = match.groupValues[2].toIntOrNull() ?: return null
                val year = match.groupValues[3].toIntOrNull() ?: return null
                val cal = GregorianCalendar(year, month - 1, day).apply { isLenient = false }
                try {
                    cal.time
                    formatCalendarIso(cal)
                } catch (_: Exception) {
                    null
                }
            }
            else -> null
        }
    }

    fun millisToIso(utcMillis: Long): String {
        val cal = GregorianCalendar(java.util.TimeZone.getTimeZone("UTC"))
        cal.timeInMillis = utcMillis
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
    }

    fun isoToUtcMillis(iso: String): Long? {
        val cal = parseIsoCalendar(iso) ?: return null
        val utc = GregorianCalendar(java.util.TimeZone.getTimeZone("UTC"))
        utc.clear()
        utc.set(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH))
        return utc.timeInMillis
    }

    fun formatBrl(amount: Double): String {
        val safeAmount = if (abs(amount) < 0.005) 0.0 else amount
        val df = DecimalFormat("#,##0.00", brlSymbols)
        val formatted = df.format(abs(safeAmount))
        return if (safeAmount < 0.0) "-R$ $formatted" else "R$ $formatted"
    }

    fun formatCompactDays(days: List<Int>): String {
        if (days.isEmpty()) return "Nenhum dia"
        val sorted = days.distinct().sorted()
        val ranges = mutableListOf<String>()
        var start = sorted.first()
        var prev = start
        for (i in 1 until sorted.size) {
            val current = sorted[i]
            if (current == prev + 1) {
                prev = current
            } else {
                ranges += if (start == prev) "$start" else "$start–$prev"
                start = current
                prev = current
            }
        }
        ranges += if (start == prev) "$start" else "$start–$prev"
        return if (sorted.size == 1) "Dia ${ranges.first()}" else "Dias ${ranges.joinToString(", ")}"
    }

    fun parseDecimalInput(raw: String): Double? {
        val cleaned = raw
            .replace("R$", "", ignoreCase = true)
            .replace("\u00A0", "")
            .replace(" ", "")
            .trim()
        if (cleaned.isEmpty()) return null

        val normalized = when {
            cleaned.contains(',') && cleaned.contains('.') -> {
                if (cleaned.lastIndexOf(',') > cleaned.lastIndexOf('.')) {
                    cleaned.replace(".", "").replace(",", ".")
                } else {
                    cleaned.replace(",", "")
                }
            }
            cleaned.contains(',') -> cleaned.replace(",", ".")
            else -> cleaned
        }
        return normalized.toDoubleOrNull()
    }

    private fun parseIsoCalendar(iso: String): GregorianCalendar? {
        val parts = iso.trim().split("-")
        if (parts.size != 3) return null
        val year = parts[0].toIntOrNull() ?: return null
        val month = parts[1].toIntOrNull() ?: return null
        val day = parts[2].toIntOrNull() ?: return null
        val cal = GregorianCalendar(year, month - 1, day).apply { isLenient = false }
        return try {
            cal.time
            cal
        } catch (_: Exception) {
            null
        }
    }

    private fun formatCalendarIso(cal: Calendar): String {
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }
}
