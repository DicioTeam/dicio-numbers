package org.dicio.numbers.lang.fr

import org.dicio.numbers.formatter.Formatter
import org.dicio.numbers.unit.MixedFraction
import org.dicio.numbers.util.Utils
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

class FrenchFormatter : Formatter("config/fr-fr") {

    override fun niceNumber(mixedFraction: MixedFraction, speech: Boolean): String {
        if (!speech) return niceNumberNotSpeech(mixedFraction)

        val sign = if (mixedFraction.negative) "moins " else ""

        if (mixedFraction.numerator == 0) {
            return sign + pronounceNumber(
                mixedFraction.whole.toDouble(), 0, true, false, false
            )
        }

        val denominator = when (mixedFraction.denominator) {
            2 -> "demi"
            3 -> "tiers"
            4 -> "quart"
            else -> pronounceNumber(
                mixedFraction.denominator.toDouble(), 0, true, false, true
            )
        }

        val numerator = if (mixedFraction.numerator == 1) {
            "un"
        } else {
            pronounceNumber(mixedFraction.numerator.toDouble(), 0, true, false, false)
        }

        val fraction = if (mixedFraction.numerator > 1 && denominator == "demi") {
            "demis"
        } else {
            denominator
        }

        return if (mixedFraction.whole == 0L) {
            "$sign$numerator $fraction"
        } else {
            sign + pronounceNumber(mixedFraction.whole.toDouble(), 0, true, false, false) +
                " et $numerator $fraction"
        }
    }

    override fun pronounceNumber(
        number: Double,
        places: Int,
        shortScale: Boolean,
        scientific: Boolean,
        ordinal: Boolean
    ): String {
        if (number == Double.POSITIVE_INFINITY) return "infini"
        if (number == Double.NEGATIVE_INFINITY) return "moins infini"
        if (java.lang.Double.isNaN(number)) return "pas un nombre"

        if (scientific || abs(number) > 999999999999999934463.0) {
            val parts = String.format(Locale.ENGLISH, "%E", number).split("E", limit = 2)
            val mantissa = parts[0].toDouble()
            val power = parts[1].toInt()
            return pronounceNumber(mantissa, places, shortScale, false, false) +
                " fois dix puissance " +
                pronounceNumber(power.toDouble(), places, shortScale, false, false)
        }

        val result = StringBuilder()
        var value = abs(number)

        if (number < 0 && (places != 0 || value >= 0.5)) {
            result.append("moins ")
        }

        val realPlaces = Utils.decimalPlacesNoFinalZeros(value, places)
        val whole = value.toLong() + if (value % 1 >= 0.5 && realPlaces == 0) 1 else 0

        if (ordinal && realPlaces == 0 && ORDINAL_NAMES.containsKey(whole)) {
            result.append(ORDINAL_NAMES[whole])
        } else {
            result.append(pronounceInteger(whole, ordinal && realPlaces == 0))
        }

        if (realPlaces > 0) {
            if (value < 1.0) result.append("zéro")
            result.append(" virgule")
            val fractional = String.format(Locale.ENGLISH, "%.${realPlaces}f", value % 1)
            // French reads decimal digits in pairs: 3.14 -> "trois virgule quatorze",
            // 3.05 -> "trois virgule zéro cinq", 3.1415 -> "trois virgule quatorze quinze"
            var i = 2
            while (i < fractional.length) {
                val pair = fractional.substring(i, minOf(i + 2, fractional.length))
                if (pair.length == 2 && pair[0] == '0') {
                    result.append(" zéro")
                }
                result.append(" ")
                result.append(pronounceInteger(pair.toLong(), false))
                i += pair.length
            }
        }

        return result.toString()
    }

    private fun pronounceInteger(number: Long, ordinal: Boolean): String {
        if (ordinal && ORDINAL_NAMES.containsKey(number)) {
            return ORDINAL_NAMES[number]!!
        }

        if (NUMBER_NAMES.containsKey(number)) {
            return NUMBER_NAMES[number]!!
        }

        if (number < 100) {
            val tens = number / 10 * 10
            val unit = number % 10
            if (number in 70..79) {
                return if (number == 71L) "soixante et onze" else "soixante-" + pronounceInteger(number - 60, false)
            }
            if (number in 80..99) {
                return if (number == 80L) "quatre-vingts"
                else "quatre-vingt-" + pronounceInteger(number - 80, false)
            }
            return NUMBER_NAMES[tens]!! +
                if (unit == 0L) "" else if (unit == 1L) " et un"
                else "-" + pronounceInteger(unit, false)
        }

        if (number < 1000) {
            val hundreds = number / 100
            val remainder = number % 100
            val prefix = if (hundreds == 1L) "cent" else pronounceInteger(hundreds, false) + " cent"
            return prefix + when {
                remainder == 0L && hundreds > 1 -> "s"
                remainder == 0L -> ""
                else -> " " + pronounceInteger(remainder, ordinal)
            }
        }

        val groups = Utils.splitByModulus(number, 1000)
        val names = mutableListOf<String>()

        for (i in groups.indices) {
            val group = groups[i]
            if (group == 0L) continue

            val name = when (i) {
                0 -> pronounceInteger(group, ordinal)
                1 -> if (group == 1L) "mille" else pronounceInteger(group, false) + " mille"
                2 -> pronounceInteger(group, false) + " million" + if (group > 1) "s" else ""
                3 -> pronounceInteger(group, false) + " milliard" + if (group > 1) "s" else ""
                else -> pronounceInteger(group, false) + " fois mille puissance $i"
            }
            names.add(name)
        }

        return names.asReversed().joinToString(" ")
    }

    override fun niceTime(
        time: LocalTime,
        speech: Boolean,
        use24Hour: Boolean,
        showAmPm: Boolean
    ): String {
        if (!speech) {
            return time.format(
                DateTimeFormatter.ofPattern(
                    if (use24Hour) "HH:mm" else if (showAmPm) "h:mm a" else "H:mm",
                    Locale.FRANCE
                )
            )
        }

        val hour = time.hour
        val minute = time.minute

        val hourText = pronounceNumberDuration(
            (if (use24Hour) hour else if (hour % 12 == 0) 12 else hour % 12).toLong()
        )

        if (minute == 0) {
            return if (hour == 0) "minuit" else if (hour == 12) "midi"
            else hourText + " heure"
        }

        val minuteText = pronounceNumberDuration(minute.toLong())
        return "$hourText heure $minuteText"
    }

    companion object {
        private val NUMBER_NAMES = mapOf(
            0L to "zéro",
            1L to "un",
            2L to "deux",
            3L to "trois",
            4L to "quatre",
            5L to "cinq",
            6L to "six",
            7L to "sept",
            8L to "huit",
            9L to "neuf",
            10L to "dix",
            11L to "onze",
            12L to "douze",
            13L to "treize",
            14L to "quatorze",
            15L to "quinze",
            16L to "seize",
            20L to "vingt",
            30L to "trente",
            40L to "quarante",
            50L to "cinquante",
            60L to "soixante"
        )

        private val ORDINAL_NAMES = mapOf(
            1L to "premier",
            2L to "deuxième",
            3L to "troisième",
            4L to "quatrième",
            5L to "cinquième",
            6L to "sixième",
            7L to "septième",
            8L to "huitième",
            9L to "neuvième",
            10L to "dixième",
            20L to "vingtième",
            30L to "trentième",
            40L to "quarantième",
            50L to "cinquantième",
            60L to "soixantième",
            80L to "quatre-vingtième",
            100L to "centième",
            1000L to "millième"
        )
    }
}
