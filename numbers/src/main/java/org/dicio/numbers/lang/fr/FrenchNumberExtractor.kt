package org.dicio.numbers.lang.fr

import org.dicio.numbers.parser.lexer.Token
import org.dicio.numbers.parser.lexer.TokenStream
import org.dicio.numbers.unit.Number
import org.dicio.numbers.util.NumberExtractorUtils

/**
 * French numbers use a vigesimal system for 70-99 ("soixante-dix" = 60+10,
 * "quatre-vingt-seize" = 4*20+16) alongside regional forms ("septante" = 70,
 * "huitante"/"octante" = 80, "nonante" = 90). Vosk commonly outputs lowercase words without
 * hyphens or accents, so all of "quatre vingt seize", "quatre-vingt-seize" and
 * "quatre vingt seize" must resolve to 96.
 */
class FrenchNumberExtractor internal constructor(private val ts: TokenStream) {
    fun numberPreferOrdinal(): Number? {
        val number = numberSuffixMultiplier()
            ?: numberSignPoint(true)

        return if (number == null) {
            null
        } else {
            divideByDenominatorIfPossible(number)
        }
    }

    fun numberPreferFraction(): Number? {
        val number = numberSuffixMultiplier()
            ?: numberSignPoint(false)

        return if (number == null) {
            numberSignPoint(true)
        } else {
            divideByDenominatorIfPossible(number)
        }
    }

    fun numberNoOrdinal(): Number? {
        // Used by DurationExtractorUtils: duration words ("quart", "demi") are handled as
        // duration tokens, not as fraction denominators, to avoid conflicts like "une heure
        // et quart" or "un quart d'heure".
        return numberSignPoint(false)
    }

    fun numberMustBeInteger(): Number? {
        val number = numberSuffixMultiplierInteger()
            ?: numberSignInteger(true)

        return if (number == null) {
            null
        } else {
            val multiplier = numberSuffixMultiplierInteger()
            if (multiplier == null) number else number.multiply(multiplier)
        }
    }

    fun divideByDenominatorIfPossible(numberToEdit: Number): Number {
        if (!numberToEdit.isOrdinal && !numberToEdit.isDecimal
            && !ts[0].hasCategory("ignore")
        ) {
            if (ts[0].hasCategory("fraction_denominator")) {
                // e.g. un quart (1/4), trois quarts (3/4), une moitie (1/2)
                ts.movePositionForwardBy(1)
                return numberToEdit.divide(ts[-1].number!!)
            } else if (ts[0].hasCategory("suffix_multiplier")) {
                ts.movePositionForwardBy(1)
                return numberToEdit.multiply(ts[-1].number)
            }
        }
        return numberToEdit
    }

    fun numberSuffixMultiplier(): Number? {
        if (ts[0].hasCategory("suffix_multiplier")) {
            ts.movePositionForwardBy(1)
            return ts[-1].number
        } else if (ts[0].hasCategory("fraction_denominator")) {
            ts.movePositionForwardBy(1)
            return Number(1).divide(ts[-1].number!!)
        } else {
            return null
        }
    }

    fun numberSuffixMultiplierInteger(): Number? {
        if (ts[0].hasCategory("suffix_multiplier") && ts[0].number!!.isInteger) {
            ts.movePositionForwardBy(1)
            return ts[-1].number
        } else {
            return null
        }
    }

    fun numberSignPoint(allowOrdinal: Boolean): Number? {
        return NumberExtractorUtils.signBeforeNumber(ts) { numberPoint(allowOrdinal) }
    }

    fun numberSignInteger(allowOrdinal: Boolean): Number? {
        return NumberExtractorUtils.signBeforeNumber(ts) { numberInteger(allowOrdinal) }
    }

    fun numberPoint(allowOrdinal: Boolean): Number? {
        var n = numberInteger(allowOrdinal).let {
            if (it == null || it.isOrdinal) {
                return@numberPoint it
            }
            it
        }

        if (ts[0].hasCategory("point")) {
            // e.g. trois virgule quatorze, trois virgule zéro cinq, 3,14
            if (!ts[1].hasCategory("digit_after_point")
                && !ts[1].hasCategory("digit")
                && !ts[1].hasCategory("teen")
                && (!NumberExtractorUtils.isRawNumber(ts[1]) || ts[2].hasCategory("ordinal_suffix"))
            ) {
                return n // a trailing comma is not part of the number
            }
            ts.movePositionForwardBy(1)

            var magnitude = 0.1
            if (ts[0].value.length > 1 && NumberExtractorUtils.isRawNumber(ts[0])) {
                for (i in 0 until ts[0].value.length) {
                    n = n.plus((ts[0].value[i].code - '0'.code) * magnitude)
                    magnitude /= 10.0
                }
                ts.movePositionForwardBy(1)
            } else {
                while (true) {
                    if (ts[0].hasCategory("digit_after_point")
                        || (ts[0].value.length == 1 && NumberExtractorUtils.isRawNumber(ts[0])
                                && !ts[1].hasCategory("ordinal_suffix"))
                    ) {
                        n = n.plus(ts[0].number!!.multiply(magnitude))
                        magnitude /= 10.0
                        ts.movePositionForwardBy(1)
                    } else if (ts[0].hasCategory("teen") && !ts[0].hasCategory("ordinal")) {
                        // French reads decimal digits in pairs: "quatorze" -> 0.14
                        n = n.plus(ts[0].number!!.multiply(magnitude / 10.0))
                        magnitude /= 100.0
                        ts.movePositionForwardBy(1)
                    } else if (ts[0].hasCategory("digit") && !ts[0].hasCategory("ordinal")) {
                        // "zéro cinq" -> 0.05, "cinq" -> 0.5
                        val twoDigits = ts[0].hasCategory("digit") && ts[1].hasCategory("digit")
                                && !ts[1].hasCategory("ordinal")
                        if (twoDigits) {
                            val pair = ts[0].number!!.integerValue() * 10 + ts[1].number!!.integerValue()
                            n = n.plus(Number(pair).multiply(magnitude / 10.0))
                            magnitude /= 100.0
                            ts.movePositionForwardBy(2)
                        } else {
                            n = n.plus(ts[0].number!!.multiply(magnitude))
                            magnitude /= 10.0
                            ts.movePositionForwardBy(1)
                        }
                    } else {
                        break
                    }
                }
            }
        } else if (ts[0].hasCategory("fraction_separator")) {
            // e.g. vingt sur cent, trois divise par quatre
            var separatorLength = 1
            if (ts[1].hasCategory("fraction_separator_secondary")) {
                separatorLength = 2
            }
            ts.movePositionForwardBy(separatorLength)
            val denominator = numberInteger(false)
            if (denominator == null) {
                ts.movePositionForwardBy(-separatorLength)
            } else {
                return n.divide(denominator)
            }
        }

        return n
    }

    fun numberInteger(allowOrdinal: Boolean): Number? {
        var n = NumberExtractorUtils.numberMadeOfGroups(ts) { _, lastMultiplier ->
            numberGroup(allowOrdinal, lastMultiplier)
        }
        if (n == null) {
            return NumberExtractorUtils.numberBigRaw(ts, allowOrdinal)
        } else if (n.isOrdinal) {
            return n
        }

        if (n.lessThan(1000)) {
            // raw number with French thousands separator, e.g. 123.045.006
            if (NumberExtractorUtils.isRawNumber(ts[-1]) && ts[0].hasCategory("thousand_separator")
                && ts[1].value.length == 3 && NumberExtractorUtils.isRawNumber(ts[1])
            ) {
                val originalPosition = ts.position - 1
                while (ts[0].hasCategory("thousand_separator") && ts[1].value.length == 3
                    && NumberExtractorUtils.isRawNumber(ts[1])
                ) {
                    n = n!!.multiply(1000).plus(ts[1].number)
                    ts.movePositionForwardBy(2)
                }

                if (ts[0].hasCategory("ordinal_suffix")) {
                    if (allowOrdinal) {
                        ts.movePositionForwardBy(1)
                        return n!!.withOrdinal(true)
                    } else {
                        ts.position = originalPosition
                        return null
                    }
                }
            }
        }

        return n
    }

    fun numberGroup(allowOrdinal: Boolean, lastMultiplier: Double): Number? {
        if (lastMultiplier < 1000) {
            return null // prevent two numbers smaller than 1000 to be one after another
        }

        val originalPosition = ts.position
        val groupValue = numberLessThan1000(allowOrdinal)
        if (groupValue != null && groupValue.isOrdinal) {
            return groupValue
        }

        val nextNotIgnore = if (groupValue == null) 0 else ts.indexOfWithoutCategory("ignore", 0)
        val ordinal = ts[nextNotIgnore].hasCategory("ordinal")
        if (ts[nextNotIgnore].hasCategory("multiplier") && (allowOrdinal || !ordinal)) {
            val multiplier = ts[nextNotIgnore].number!!
            if (multiplier.lessThan(lastMultiplier)) {
                ts.movePositionForwardBy(nextNotIgnore + 1)
                return if (groupValue == null) {
                    multiplier.withOrdinal(ordinal)
                } else {
                    multiplier.multiply(groupValue).withOrdinal(ordinal)
                }
            }
        } else {
            return groupValue
        }

        ts.position = originalPosition
        return null
    }

    /**
     * e.g. "deux cents quatre vingt seize", "cent", "mille neuf cent quatre vingt dix", "250"
     */
    fun numberLessThan1000(allowOrdinal: Boolean): Number? {
        val originalPosition = ts.position

        if (NumberExtractorUtils.isRawNumber(ts[0]) && !ts[0].number!!.isDecimal
            && ts[0].number!!.moreThan(99) && ts[0].number!!.lessThan(1000)
        ) {
            return rawNumberWithOrdinalSuffix(allowOrdinal)
        }

        if (ts[0].hasCategory("ordinal") && !allowOrdinal) {
            return null
        }

        var hundreds: Long = -1
        if (ts[0].hasCategory("ordinal") && ts[0].hasCategory("hundred")) {
            return ordinalWordIfAllowed(allowOrdinal, 100, 1)
        } else if (ts[0].hasCategory("hundred") && !ts[0].hasCategory("ordinal")) {
            hundreds = 100
            ts.movePositionForwardBy(1)
        } else if (isPlainDigitOrTeenForHundreds(ts[0]) && ts[1].hasCategory("hundred")) {
            if (ts[1].hasCategory("ordinal")) {
                return ordinalWordIfAllowed(allowOrdinal, ts[0].number!!.integerValue() * 100, 2)
            }
            hundreds = ts[0].number!!.integerValue() * 100
            ts.movePositionForwardBy(2)
        }

        if (hundreds > 0 && ts[0].isValue("et") && ts[1].hasCategory("number")) {
            ts.movePositionForwardBy(1) // tolerate "deux cent et un"
        }

        val lessThan100 = numberLessThan100(allowOrdinal)
        if (lessThan100 == null) {
            if (hundreds < 0) {
                ts.position = originalPosition
                return null
            }
            return Number(hundreds)
        }
        return Number((if (hundreds < 0) 0 else hundreds) + lessThan100.integerValue(), lessThan100.isOrdinal)
    }

    private fun isPlainDigitOrTeenForHundreds(token: Token): Boolean {
        return (token.hasCategory("digit") || token.hasCategory("teen"))
            && !token.hasCategory("ordinal")
            && !token.isNumberEqualTo(0)
            && !token.isNumberEqualTo(10)
    }

    private fun numberLessThan100(allowOrdinal: Boolean): Number? {
        val originalPosition = ts.position
        val first = ts[0]
        if (first.hasCategory("ordinal") && !allowOrdinal) {
            return null
        }

        // "quatre vingt(s)" = 80, optionally followed by 0..19 e.g. "quatre vingt seize" = 96
        if (first.hasCategory("digit") && first.isNumberEqualTo(4)
            && ts[1].hasCategory("tens") && ts[1].isNumberEqualTo(20)
            && !ts[1].hasCategory("ordinal")
        ) {
            ts.movePositionForwardBy(2)
            val remainder = numberFrom0To19(allowOrdinal)
            return Number(80 + (remainder?.integerValue() ?: 0), remainder?.isOrdinal == true)
        }

        if (first.hasCategory("tens")) {
            val base = first.number!!.integerValue()
            if (first.hasCategory("ordinal") && !allowOrdinal) {
                return null
            }
            ts.movePositionForwardBy(1)

            val addition = when {
                // "soixante dix sept" = 77, "soixante dix" = 70, "soixante et onze" = 71
                base == 60L -> numberFromSixty(allowOrdinal)
                // "septante", "huitante", "octante", "nonante", "vingt", ...
                else -> numberAfterTens(base, allowOrdinal)
            }
            return Number(base + (addition?.integerValue() ?: 0), addition?.isOrdinal == true)
        }

        if (first.hasCategory("teen")) {
            var value = first.number!!.integerValue()
            val ordinal = first.hasCategory("ordinal")
            ts.movePositionForwardBy(1)

            if (value == 10L && !ordinal && ts[0].hasCategory("digit")
                && ts[0].number!!.integerValue() >= 7 && !ts[0].hasCategory("ordinal")
            ) {
                // "dix sept", "dix huit", "dix neuf" (Vosk usually drops the hyphen)
                value += ts[0].number!!.integerValue()
                ts.movePositionForwardBy(1)
            }
            return Number(value, ordinal)
        }

        if (first.hasCategory("digit")) {
            if (first.isNumberEqualTo(0) && ts[-1].hasCategory("hundred")) {
                return null // do not allow "cent zero"
            }
            ts.movePositionForwardBy(1)
            return first.number!!.withOrdinal(first.hasCategory("ordinal"))
        }

        if (NumberExtractorUtils.isRawNumber(first) && !first.number!!.isDecimal
            && first.number!!.lessThan(100)
        ) {
            return rawNumberWithOrdinalSuffix(allowOrdinal)
        }

        ts.position = originalPosition
        return null
    }

    /**
     * The part after "soixante" (60): 67-69 ("sept", "huit", "neuf"), 70-76 ("dix", "onze".."seize"),
     * 77-79 ("dix sept", "dix huit", "dix neuf"), or 71 ("et onze").
     */
    private fun numberFromSixty(allowOrdinal: Boolean): Number? {
        val originalPosition = ts.position
        if (ts[0].isValue("et") && ts[1].hasCategory("teen") && ts[1].isNumberEqualTo(11)) {
            val ordinal = ts[1].hasCategory("ordinal")
            if (ordinal && !allowOrdinal) return null
            ts.movePositionForwardBy(2)
            return Number(11, ordinal)
        }

        if (ts[0].hasCategory("teen") && !ts[0].hasCategory("ordinal") && ts[0].isNumberEqualTo(10)) {
            ts.movePositionForwardBy(1)
            if (ts[0].hasCategory("digit") && ts[0].number!!.integerValue() >= 7
                && !ts[0].hasCategory("ordinal")
            ) {
                val value = 10 + ts[0].number!!.integerValue()
                ts.movePositionForwardBy(1)
                return Number(value)
            }
            return Number(10)
        }

        if (ts[0].hasCategory("digit") && ts[0].number!!.integerValue() >= 7
            && !ts[0].hasCategory("ordinal")
        ) {
            val value = ts[0].number!!.integerValue()
            ts.movePositionForwardBy(1)
            return Number(value)
        }

        // Vosk drops hyphens: "soixante douze" = 72, "soixante seize" = 76
        if (ts[0].hasCategory("teen") && ts[0].number!!.integerValue() in 11..16
            && !ts[0].hasCategory("ordinal")
        ) {
            val value = ts[0].number!!.integerValue()
            ts.movePositionForwardBy(1)
            return Number(value)
        }

        ts.position = originalPosition
        return null
    }

    /**
     * The part after a tens token (20..90), excluding 60: "et un" / "et onze", or a plain
     * digit/teen (Vosk often drops "et" and hyphens).
     */
    private fun numberAfterTens(base: Long, allowOrdinal: Boolean): Number? {
        val originalPosition = ts.position
        var offset = 0
        if (ts[0].isValue("et")) {
            offset = 1
        }
        val token = ts[offset]
        if (token.hasCategory("ordinal") && !allowOrdinal) {
            return null
        }

        if (token.hasCategory("digit") && !token.isNumberEqualTo(0)) {
            val value = token.number!!
            ts.movePositionForwardBy(offset + 1)
            return value.withOrdinal(token.hasCategory("ordinal"))
        }
        if (offset == 1 && token.hasCategory("teen") && token.isNumberEqualTo(11)) {
            ts.movePositionForwardBy(2)
            return Number(11, token.hasCategory("ordinal"))
        }
        // "quatre vingt dix" / "nonante dix" are handled as tens+teen elsewhere, but tolerate
        // "quatre vingt dix sept" by falling through to the 0..19 parser
        if (base == 80L && token.hasCategory("teen") && !token.hasCategory("ordinal")) {
            ts.position = originalPosition
            return numberFrom0To19(allowOrdinal)
        }

        ts.position = originalPosition
        return null
    }

    /** Parse 0..19 after "quatre vingt(s)" (80) or after a multiplier, e.g. "dix neuf" = 19. */
    private fun numberFrom0To19(allowOrdinal: Boolean): Number? {
        val originalPosition = ts.position
        var offset = 0
        if (ts[0].isValue("et")) {
            offset = 1
        }
        val token = ts[offset]
        if (token.hasCategory("ordinal") && !allowOrdinal) {
            return null
        }

        if (token.hasCategory("teen")) {
            var value = token.number!!.integerValue()
            ts.movePositionForwardBy(offset + 1)
            if (value == 10L && !token.hasCategory("ordinal") && ts[0].hasCategory("digit")
                && ts[0].number!!.integerValue() >= 7 && !ts[0].hasCategory("ordinal")
            ) {
                value += ts[0].number!!.integerValue()
                ts.movePositionForwardBy(1)
            }
            return Number(value, token.hasCategory("ordinal"))
        }
        if (token.hasCategory("digit") && !token.isNumberEqualTo(0)) {
            val value = token.number!!
            ts.movePositionForwardBy(offset + 1)
            return value.withOrdinal(token.hasCategory("ordinal"))
        }

        ts.position = originalPosition
        return null
    }

    private fun rawNumberWithOrdinalSuffix(allowOrdinal: Boolean): Number? {
        val ordinal = ts[1].hasCategory("ordinal_suffix")
        if (ordinal && !allowOrdinal) {
            return null
        }
        ts.movePositionForwardBy(if (ordinal) 2 else 1)
        return ts[if (ordinal) -2 else -1].number!!.withOrdinal(ordinal)
    }

    private fun ordinalWordIfAllowed(allowOrdinal: Boolean, value: Long, tokens: Int): Number? {
        if (!allowOrdinal) return null
        ts.movePositionForwardBy(tokens)
        return Number(value, true)
    }
}
