package org.dicio.numbers.lang.es

import org.dicio.numbers.formatter.Formatter
import org.dicio.numbers.unit.MixedFraction
import org.dicio.numbers.util.Utils
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs

class SpanishFormatter : Formatter("config/es-es") {

    override fun niceNumber(mixedFraction: MixedFraction, speech: Boolean): String {
        if (speech) {
            val sign = if (mixedFraction.negative) "menos " else ""
            if (mixedFraction.numerator == 0) {
                return sign + pronouncePositive(mixedFraction.whole, false)
            }

            val plural = mixedFraction.numerator != 1
            val numeratorString = if (mixedFraction.numerator == 1) {
                "un"
            } else {
                pronounceBeforeMultiplier(mixedFraction.numerator.toLong())
            }
            val denominatorString = formatFractionDenominator(mixedFraction.denominator, plural)

            return if (mixedFraction.whole == 0L) {
                "$sign$numeratorString $denominatorString"
            } else {
                (sign + pronouncePositive(mixedFraction.whole, false)
                        + " y " + numeratorString + " " + denominatorString)
            }
        } else {
            return niceNumberNotSpeech(mixedFraction)
        }
    }

    private fun formatFractionDenominator(denominator: Int, plural: Boolean): String {
        val singular = when {
            denominator == 2 -> "medio"
            denominator == 3 -> "tercio"
            denominator in 4..10 -> pronouncePositive(denominator.toLong(), true)
            isPowerOfTen(denominator) -> pronouncePositive(denominator.toLong(), true)
            else -> {
                val base = stripAcuteAccents(pronounceBeforeMultiplier(denominator.toLong()))
                val stem = if (base.endsWith("a")) base.dropLast(1) else base
                stem + "avo"
            }
        }
        return if (plural) singular + "s" else singular
    }

    private fun isPowerOfTen(value: Int): Boolean {
        if (value < 100) return false
        var n = value
        while (n % 10 == 0) {
            n /= 10
        }
        return n == 1
    }

    private fun stripAcuteAccents(text: String): String {
        return text
            .replace('á', 'a')
            .replace('é', 'e')
            .replace('í', 'i')
            .replace('ó', 'o')
            .replace('ú', 'u')
    }

    override fun pronounceNumber(number: Double, places: Int, shortScale: Boolean, scientific: Boolean, ordinal: Boolean): String {
        if (number == Double.POSITIVE_INFINITY) return "infinito"
        if (number == Double.NEGATIVE_INFINITY) return "menos infinito"
        if (java.lang.Double.isNaN(number)) return "no es un número"

        if (scientific || abs(number) >= 9223372036854775808.0) {
            val scientificFormatted = String.format(Locale.ENGLISH, "%E", number)
            val parts = scientificFormatted.split("E".toRegex(), limit = 2).toTypedArray()
            val power = parts[1].toInt().toDouble()
            if (power != 0.0) {
                val n = parts[0].toDouble()
                return String.format(
                    "%s por diez a la %s",
                    pronounceNumber(n, places, shortScale, false, false),
                    pronounceNumber(power, places, shortScale, false, false)
                )
            }
        }

        val result = StringBuilder()
        var varNumber = number
        if (varNumber < 0) {
            varNumber = -varNumber
            if (places != 0 || varNumber >= 0.5) result.append("menos ")
        }

        val realPlaces = Utils.decimalPlacesNoFinalZeros(varNumber, places)
        val numberIsWhole = realPlaces == 0
        val numberLong = varNumber.toLong() + (if (varNumber % 1 >= 0.5 && numberIsWhole) 1 else 0)

        result.append(pronouncePositive(numberLong, ordinal && numberIsWhole))

        if (realPlaces > 0) {
            if (result.toString() == "menos " || result.isEmpty()) result.append("cero")
            // Spanish context: "coma" is the standard decimal separator
            result.append(" coma")
            val fractionalPart = String.format(Locale.ENGLISH, "%." + realPlaces + "f", varNumber % 1)
            for (i in 2 until fractionalPart.length) {
                result.append(" ")
                result.append(NUMBER_NAMES[(fractionalPart[i].code - '0'.code).toLong()])
            }
        }
        return result.toString()
    }

    private fun pronouncePositive(n: Long, ordinal: Boolean): String {
        if (ordinal) {
            if (n == 0L) return "cero"
            ORDINAL_NAMES[n]?.let { return it }
            return when {
                n >= 1_000_000_000_000_000_000L -> pronounceScaleOrdinal(n, 1_000_000_000_000_000_000L, "trillonésimo")
                n >= 1_000_000_000_000L -> pronounceScaleOrdinal(n, 1_000_000_000_000L, "billonésimo")
                n >= 1_000_000L -> pronounceScaleOrdinal(n, 1_000_000L, "millonésimo")
                n >= 1000L -> pronounceScaleOrdinal(n, 1000L, "milésimo")
                n >= 100L -> buildString {
                    append(ORDINAL_HUNDREDS[n / 100 * 100])
                    val rem = n % 100
                    if (rem > 0) append(" ").append(pronouncePositive(rem, true))
                }
                else -> buildString {
                    append(ORDINAL_TENS[n / 10 * 10])
                    val rem = n % 10
                    if (rem > 0) append(" ").append(pronouncePositive(rem, true))
                }
            }
        }

        NUMBER_NAMES[n]?.let { return it }
        return when {
            n >= 1_000_000_000_000_000_000L -> pronounceScaleCardinal(n, 1_000_000_000_000_000_000L, "trillón", "trillones")
            n >= 1_000_000_000_000L -> pronounceScaleCardinal(n, 1_000_000_000_000L, "billón", "billones")
            n >= 1_000_000L -> pronounceScaleCardinal(n, 1_000_000L, "millón", "millones")
            n >= 1000L -> buildString {
                val q = n / 1000L
                if (q == 1L) {
                    append("mil")
                } else {
                    append(pronounceBeforeMultiplier(q)).append(" mil")
                }
                val rem = n % 1000L
                if (rem > 0) append(" ").append(pronouncePositive(rem, false))
            }
            n >= 100L -> buildString {
                append(HUNDRED_NAMES[n / 100 * 100])
                val rem = n % 100
                if (rem > 0) append(" ").append(pronouncePositive(rem, false))
            }
            n >= 30L -> buildString {
                append(NUMBER_NAMES[n / 10 * 10])
                val rem = n % 10
                if (rem > 0) append(" y ").append(pronouncePositive(rem, false))
            }
            else -> ""
        }
    }

    private fun pronounceScaleCardinal(n: Long, scale: Long, singular: String, plural: String): String {
        val q = n / scale
        val rem = n % scale
        return buildString {
            if (q == 1L) {
                append("un ").append(singular)
            } else {
                append(pronounceBeforeMultiplier(q)).append(" ").append(plural)
            }
            if (rem > 0) append(" ").append(pronouncePositive(rem, false))
        }
    }

    private fun pronounceScaleOrdinal(n: Long, scale: Long, ordinalSuffix: String): String {
        val q = n / scale
        val rem = n % scale
        return if (rem == 0L) {
            if (q == 1L) ordinalSuffix else "${pronounceBeforeMultiplier(q)} $ordinalSuffix"
        } else {
            "${pronouncePositive(n - rem, false)} ${pronouncePositive(rem, true)}"
        }
    }

    private fun pronounceBeforeMultiplier(q: Long): String {
        val base = pronouncePositive(q, false)
        return when {
            base == "uno" -> "un"
            base == "veintiuno" -> "veintiún"
            base.endsWith(" veintiuno") -> base.dropLast(9) + "veintiún"
            base.endsWith(" uno") -> base.dropLast(1)
            else -> base
        }
    }

    override fun niceTime(time: LocalTime, speech: Boolean, use24Hour: Boolean, showAmPm: Boolean): String {
        if (speech) {
            val result = StringBuilder()
            if (use24Hour) {
                result.append(getHourName(time.hour))
                appendMinuteSuffix(result, time.minute)
            } else {
                if (time.hour == 0 && time.minute == 0) return "medianoche"
                if (time.hour == 12 && time.minute == 0) return "mediodía"

                val hour12 = if (time.hour % 12 == 0) 12 else time.hour % 12
                if (time.minute == 45) {
                    val nextHour = (hour12 % 12) + 1
                    result.append(getHourName(nextHour)).append(" menos cuarto")
                } else {
                    result.append(getHourName(hour12))
                    appendMinuteSuffix(result, time.minute)
                }

                if (showAmPm) {
                    when {
                        time.hour < 6 -> result.append(" de la madrugada")
                        time.hour < 12 -> result.append(" de la mañana")
                        time.hour < 20 -> result.append(" de la tarde")
                        else -> result.append(" de la noche")
                    }
                }
            }
            return result.toString()
        } else {
            if (use24Hour) {
                return time.format(DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH))
            } else {
                val result = time.format(
                    DateTimeFormatter.ofPattern(
                        if (showAmPm) "K:mm a" else "K:mm",
                        Locale.ENGLISH
                    )
                )
                return if (result.startsWith("0:")) {
                    "12:" + result.substring(2)
                } else {
                    result
                }
            }
        }
    }

    private fun appendMinuteSuffix(result: StringBuilder, minute: Int) {
        when (minute) {
            0 -> result.append(" en punto")
            15 -> result.append(" y cuarto")
            30 -> result.append(" y media")
            else -> result.append(" y ").append(pronouncePositive(minute.toLong(), false))
        }
    }

    private fun getHourName(hour: Int): String {
        return when (hour) {
            0 -> "las cero"
            1 -> "la una"
            21 -> "las veintiuna"
            else -> "las " + pronouncePositive(hour.toLong(), false)
        }
    }

    override fun pronounceNumberDuration(number: Long): String {
        return pronounceBeforeMultiplier(number)
    }

    override fun pronounceNumberDuration(number: Long, unit: ChronoUnit): String {
        if (unit == ChronoUnit.HOURS) {
            val base = pronouncePositive(number, false)
            return when {
                base == "uno" -> "una"
                base == "veintiuno" -> "veintiuna"
                base.endsWith(" veintiuno") -> base.dropLast(9) + "veintiuna"
                base.endsWith(" uno") -> base.dropLast(1) + "a"
                else -> base
            }
        }
        return pronounceNumberDuration(number)
    }

    companion object {
        private val NUMBER_NAMES = mapOf(
            0L to "cero", 1L to "uno", 2L to "dos", 3L to "tres", 4L to "cuatro", 5L to "cinco",
            6L to "seis", 7L to "siete", 8L to "ocho", 9L to "nueve", 10L to "diez",
            11L to "once", 12L to "doce", 13L to "trece", 14L to "catorce", 15L to "quince",
            16L to "dieciséis", 17L to "diecisiete", 18L to "dieciocho", 19L to "diecinueve",
            20L to "veinte", 21L to "veintiuno", 22L to "veintidós", 23L to "veintitrés", 24L to "veinticuatro",
            25L to "veinticinco", 26L to "veintiséis", 27L to "veintisiete", 28L to "veintiocho", 29L to "veintinueve",
            30L to "treinta", 40L to "cuarenta", 50L to "cincuenta", 60L to "sesenta", 70L to "setenta",
            80L to "ochenta", 90L to "noventa", 100L to "cien"
        )
        // Spanish context: Hundreds have special names, e.g., 500 is "quinientos", not "cinco cientos".
        private val HUNDRED_NAMES = mapOf(
            100L to "ciento", 200L to "doscientos", 300L to "trescientos", 400L to "cuatrocientos", 500L to "quinientos",
            600L to "seiscientos", 700L to "setecientos", 800L to "ochocientos", 900L to "novecientos"
        )
        // Includes ordinals 1..19, tens 20..90, and hundreds 100..900.
        private val ORDINAL_NAMES = mapOf(
            1L to "primero", 2L to "segundo", 3L to "tercero", 4L to "cuarto", 5L to "quinto",
            6L to "sexto", 7L to "séptimo", 8L to "octavo", 9L to "noveno", 10L to "décimo",
            11L to "undécimo", 12L to "duodécimo", 13L to "decimotercero", 14L to "decimocuarto",
            15L to "decimoquinto", 16L to "decimosexto", 17L to "decimoséptimo",
            18L to "decimoctavo", 19L to "decimonoveno"
        )
        private val ORDINAL_TENS = mapOf(
            20L to "vigésimo", 30L to "trigésimo", 40L to "cuadragésimo", 50L to "quincuagésimo",
            60L to "sexagésimo", 70L to "septuagésimo", 80L to "octogésimo", 90L to "nonagésimo"
        )
        private val ORDINAL_HUNDREDS = mapOf(
            100L to "centésimo", 200L to "ducentésimo", 300L to "tricentésimo",
            400L to "cuadringentésimo", 500L to "quingentésimo", 600L to "sexcentésimo",
            700L to "septingentésimo", 800L to "octingentésimo", 900L to "noningentésimo"
        )
    }
}