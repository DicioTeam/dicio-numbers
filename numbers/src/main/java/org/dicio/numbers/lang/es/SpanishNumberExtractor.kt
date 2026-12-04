package org.dicio.numbers.lang.es

import org.dicio.numbers.parser.lexer.TokenStream
import org.dicio.numbers.unit.Number
import org.dicio.numbers.unit.isNullOrZero
import org.dicio.numbers.util.NumberExtractorUtils

class SpanishNumberExtractor internal constructor(private val ts: TokenStream) {

    fun numberPreferOrdinal(): Number? {
        val number = numberSuffixMultiplier() // first try with suffix multiplier, e.g. docena
            ?: numberSignPoint(true) // then try with normal number

        return if (number == null) {
            null
        } else {
            // a number was found, maybe it has a valid denominator?
            divideByDenominatorIfPossible(number)
        }
    }

    fun numberPreferFraction(): Number? {
        val number = numberSuffixMultiplier() // first try with suffix multiplier, e.g. docena
            ?: numberSignPoint(false) // then try without ordinal

        return if (number == null) {
            // maybe an ordinal number?
            numberSignPoint(true)
        } else {
            // a number was found, maybe it has a valid denominator?
            divideByDenominatorIfPossible(number)
        }
    }

    fun numberNoOrdinal(): Number? {
        // Used internally for duration parsing.
        val number = numberSuffixMultiplier() // first try with suffix multiplier, e.g. docena
            ?: numberSignPoint(false) // then try without ordinal

        return if (number == null) {
            null
        } else {
            divideByDenominatorIfPossible(number)
        }
    }

    fun numberMustBeInteger(): Number? {
        val number = numberSuffixMultiplierInteger() // first try with suffix multiplier, e.g. docena
            ?: numberSignInteger(true) // then try with normal number

        return if (number == null) {
            null
        } else {
            val multiplier = numberSuffixMultiplierInteger()
            multiplier?.let { number.multiply(it) } ?: number
        }
    }

    fun divideByDenominatorIfPossible(numberToEdit: Number): Number {
        // If numberToEdit is directly followed by a fraction denominator or ordinal number then it
        // is a fraction (only if numberToEdit is not ordinal or already decimal).
        if (!numberToEdit.isOrdinal && !numberToEdit.isDecimal && !ts[0].hasCategory("ignore")) {
            if (ts[0].hasCategory("fraction_denominator")) {
                // e.g. "dos tercios", "tres doceavos", "dos diecisieteavos"
                ts.movePositionForwardBy(1)
                return numberToEdit.divide(ts[-1].number!!)
            }

            if (ts[0].isValue("por") && ts[1].isValue("ciento")) {
                ts.movePositionForwardBy(2)
                return numberToEdit.divide(100L)
            }
            if (ts[0].isValue("por") && ts[1].isValue("mil")) {
                ts.movePositionForwardBy(2)
                return numberToEdit.divide(1000L)
            }

            val originalPosition = ts.position
            val denominator = numberInteger(true)
            if (denominator == null) {
                // no denominator found: maybe a custom multiplier? e.g. media (=0.5), docena (=12)
                if (ts[0].hasCategory("suffix_multiplier")) {
                    ts.movePositionForwardBy(1)
                    val multiplier = ts[-1].number!!
                    if (multiplier.isDecimal
                        && (1 / multiplier.decimalValue()).toLong().toDouble() == (1 / multiplier.decimalValue())
                    ) {
                        // preserve integerness when exact, e.g. dieciséis cuartos -> 4
                        return numberToEdit.divide((1 / multiplier.decimalValue()).toLong())
                    }
                    return numberToEdit.multiply(multiplier)
                }
            } else if (denominator.isOrdinal && denominator.moreThan(2)) {
                return numberToEdit.divide(denominator) // valid denominator, e.g. un quinto
            } else {
                // invalid denominator, e.g. seis primeros
                ts.position = originalPosition
            }
        }
        return numberToEdit
    }

    fun numberSuffixMultiplier(): Number? {
        if (ts[0].hasCategory("suffix_multiplier")) {
            ts.movePositionForwardBy(1)
            return ts[-1].number
        }
        return null
    }

    fun numberSuffixMultiplierInteger(): Number? {
        if (ts[0].hasCategory("suffix_multiplier") && ts[0].number!!.isInteger) {
            ts.movePositionForwardBy(1)
            return ts[-1].number
        }
        return null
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
                // numbers cannot start with just "coma" / "," / "."
                // no point or fraction separator can appear after an ordinal number
                return@numberPoint it
            }
            it
        }

        if (ts[0].hasCategory("point")) {
            // parse decimal indicator from e.g. "veintiuno coma cuatro", "tres coma catorce", "3645,7183"
            val originalPosition = ts.position
            val isSpokenPoint = !ts[0].isValue(",")
            ts.movePositionForwardBy(1)

            val fracDigits = StringBuilder()
            if (ts[0].value.length > 1 && NumberExtractorUtils.isRawNumber(ts[0]) && !ts[1].hasCategory("ordinal_suffix")) {
                fracDigits.append(ts[0].value)
                ts.movePositionForwardBy(1)
            } else {
                // consume leading zeros first (e.g. "cuatro coma cero veinticinco" -> "025")
                while (ts[0].isNumberEqualTo(0) && (
                            ts[0].hasCategory("digit_after_point") ||
                                    (ts[0].value.length == 1 && NumberExtractorUtils.isRawNumber(ts[0]) && !ts[1].hasCategory("ordinal_suffix"))
                            )
                ) {
                    fracDigits.append('0')
                    ts.movePositionForwardBy(1)
                }

                if (isSpokenPoint && (
                            ts[0].hasCategory("teen") || ts[0].hasCategory("tens") || ts[0].hasCategory("hundred")
                            ) && !ts[0].hasCategory("ordinal")
                ) {
                    val spoken = NumberExtractorUtils.numberLessThan1000(ts, false)
                    if (spoken != null) {
                        fracDigits.append(spoken.integerValue().toString())
                    }
                } else if (ts[0].value.length > 1 && NumberExtractorUtils.isRawNumber(ts[0]) && !ts[1].hasCategory("ordinal_suffix")) {
                    fracDigits.append(ts[0].value)
                    ts.movePositionForwardBy(1)
                } else {
                    while (ts[0].hasCategory("digit_after_point") || (
                                ts[0].value.length == 1 && NumberExtractorUtils.isRawNumber(ts[0]) && !ts[1].hasCategory("ordinal_suffix")
                                )
                    ) {
                        fracDigits.append(ts[0].number!!.integerValue().toString())
                        ts.movePositionForwardBy(1)
                    }
                }
            }

            if (fracDigits.isEmpty()) {
                // lone trailing comma/point or non-digit word after comma (e.g. "10, veinte")
                ts.position = originalPosition
                return n
            }

            n = appendFractionDigits(n, fracDigits.toString())
        } else if (ts[0].isValue(".")
            && ts[-1].spacesFollowing.isEmpty()
            && ts[0].spacesFollowing.isEmpty()
            && NumberExtractorUtils.isRawNumber(ts[-1])
            && !ts[-2].hasCategory("thousand_separator")
            && NumberExtractorUtils.isRawNumber(ts[1])
            && !ts[2].hasCategory("ordinal_suffix")
        ) {
            // Hybrid "." decimal (e.g. "3.14", "0.5", "0.500", "12.5", "1234.56")
            ts.movePositionForwardBy(1)
            val rawDigits = ts[0].value
            ts.movePositionForwardBy(1)
            n = appendFractionDigits(n, rawDigits)
        } else if (ts[0].hasCategory("fraction_separator")) {
            // parse fraction from e.g. "veinte dividido entre cien", "tres partido por cuatro"
            val originalPosition = ts.position
            ts.movePositionForwardBy(1)
            if (ts[0].hasCategory("fraction_separator_secondary")) {
                ts.movePositionForwardBy(1)
            }
            val denominator = numberInteger(false)
            if (denominator.isNullOrZero()) {
                ts.position = originalPosition // not a fraction or division by zero, reset
            } else {
                return n.divide(denominator)
            }
        }

        return n
    }

    private fun appendFractionDigits(integerPart: Number, fracDigits: String): Number {
        if (integerPart.isInteger) {
            return Number("${integerPart.integerValue()}.$fracDigits".toDouble())
        }
        var res = integerPart
        var magnitude = 0.1
        for (ch in fracDigits) {
            res = res.plus((ch.code - '0'.code) * magnitude)
            magnitude /= 10.0
        }
        return res
    }

    fun numberInteger(allowOrdinal: Boolean): Number? {
        var groups: Number? = null
        var lastMultiplier = Double.MAX_VALUE
        while (true) {
            val posBeforeSkip = ts.position
            val groupWithScale = ts.tryOrSkipCategory("ignore", groups != null) {
                numberGroupLongScaleWithScale(ts, allowOrdinal, lastMultiplier)
            } ?: break

            val (group, scale) = groupWithScale
            if (groups != null && groups.isOrdinal && !group.isOrdinal) {
                // Ordinal prefix (e.g. "millonésimo") can only combine with trailing ordinal ("primero")
                ts.position = posBeforeSkip
                break
            }

            groups = groups?.plus(group) ?: group
            if (group.isOrdinal) {
                groups = groups.withOrdinal(true)
            }
            lastMultiplier = scale

            if (groups.isOrdinal && scale < 1000.0) {
                break // reached sub-thousand ordinal, nothing else can follow
            }
        }

        var n = groups
        if (n == null) {
            // try to parse big raw numbers (>=1000), e.g. 1207
            return NumberExtractorUtils.numberBigRaw(ts, allowOrdinal)
        } else if (n.isOrdinal) {
            return n
        }

        if (!n.isZero && n.lessThan(1000)) {
            // parse raw number n separated by dot, e.g. 1.000, 123.045.006
            if (NumberExtractorUtils.isRawNumber(ts[-1])
                && ts[-1].spacesFollowing.isEmpty()
                && ts[0].hasCategory("thousand_separator")
                && ts[0].spacesFollowing.isEmpty()
                && ts[1].value.length == 3
                && NumberExtractorUtils.isRawNumber(ts[1])
            ) {
                val originalPosition = ts.position - 1
                while (ts[-1].spacesFollowing.isEmpty()
                    && ts[0].hasCategory("thousand_separator")
                    && ts[0].spacesFollowing.isEmpty()
                    && ts[1].value.length == 3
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

    companion object {
        private fun spanishNumberLessThan1000(ts: TokenStream, allowOrdinal: Boolean): Number? {
            var n = NumberExtractorUtils.numberLessThan1000(ts, allowOrdinal) ?: return null
            if (allowOrdinal && n.isOrdinal) {
                if (ts[-1].hasCategory("hundred")) {
                    val nextNotIgnore = ts.indexOfWithoutCategory("ignore", 0)
                    if (ts[nextNotIgnore].hasCategory("ordinal")) {
                        if (ts[nextNotIgnore].hasCategory("tens")) {
                            n = n.plus(ts[nextNotIgnore].number).withOrdinal(true)
                            ts.movePositionForwardBy(nextNotIgnore + 1)
                            val digitIdx = ts.indexOfWithoutCategory("ignore", 0)
                            if (ts[digitIdx].hasCategory("ordinal") && ts[digitIdx].hasCategory("digit")) {
                                n = n.plus(ts[digitIdx].number).withOrdinal(true)
                                ts.movePositionForwardBy(digitIdx + 1)
                            }
                        } else if (ts[nextNotIgnore].hasCategory("teen") || ts[nextNotIgnore].hasCategory("digit")) {
                            n = n.plus(ts[nextNotIgnore].number).withOrdinal(true)
                            ts.movePositionForwardBy(nextNotIgnore + 1)
                        }
                    }
                } else if (ts[-1].hasCategory("tens")) {
                    val nextNotIgnore = ts.indexOfWithoutCategory("ignore", 0)
                    if (ts[nextNotIgnore].hasCategory("ordinal") && ts[nextNotIgnore].hasCategory("digit")) {
                        n = n.plus(ts[nextNotIgnore].number).withOrdinal(true)
                        ts.movePositionForwardBy(nextNotIgnore + 1)
                    }
                }
            }
            return n
        }

        private fun spanishNumberGroupThousand(ts: TokenStream, allowOrdinal: Boolean): Number? {
            val groupValue = spanishNumberLessThan1000(ts, allowOrdinal)
            if (groupValue != null && groupValue.isOrdinal) {
                return groupValue
            }

            val nextNotIgnore = if (groupValue == null) 0 else ts.indexOfWithoutCategory("ignore", 0)
            val ordinal = ts[nextNotIgnore].hasCategory("ordinal")
            if (ts[nextNotIgnore].hasCategory("multiplier")
                && (allowOrdinal || !ordinal)
                && ts[nextNotIgnore].number!!.integerValue() == 1000L
            ) {
                val multiplier = ts[nextNotIgnore].number!!
                ts.movePositionForwardBy(nextNotIgnore + 1)
                return if (groupValue == null) {
                    multiplier.withOrdinal(ordinal)
                } else {
                    multiplier.multiply(groupValue).withOrdinal(ordinal)
                }
            } else {
                return groupValue
            }
        }

        private fun numberGroupLongScaleWithScale(
            ts: TokenStream,
            allowOrdinal: Boolean,
            lastMultiplier: Double
        ): Pair<Number, Double>? {
            if (lastMultiplier < 1_000_000) {
                return null // prevent two numbers smaller than 1_000_000 to be one after another
            }

            val originalPosition = ts.position
            var first = spanishNumberGroupThousand(ts, allowOrdinal)
            if (first == null) {
                first = spanishNumberLessThan1000(ts, allowOrdinal)
                if (first != null && first.isOrdinal) {
                    return first to first.integerValue().toDouble()
                }

                if (first == null) {
                    if (NumberExtractorUtils.isRawNumber(ts[0])
                        && ts[0].number!!.lessThan(1_000_000)
                    ) {
                        val ordinal = ts[1].hasCategory("ordinal_suffix")
                        if (ordinal) {
                            if (!allowOrdinal) {
                                return null
                            }
                            ts.movePositionForwardBy(2)
                            val rawOrd = ts[-2].number!!.withOrdinal(true)
                            return rawOrd to rawOrd.integerValue().toDouble()
                        }
                        ts.movePositionForwardBy(1)
                        first = ts[-1].number
                    }
                }
            } else if (first.isOrdinal) {
                if (first.lessThan(1000)) {
                    return first to first.integerValue().toDouble()
                }
                // e.g. "milésimo vigésimo quinto" -> 1025 (ordinal)
                val nextNotIgnore = ts.indexOfWithoutCategory("ignore", 0)
                ts.movePositionForwardBy(nextNotIgnore)
                val second = spanishNumberLessThan1000(ts, true)
                return if (second != null && second.isOrdinal) {
                    first.plus(second).withOrdinal(true) to 1.0
                } else {
                    ts.movePositionForwardBy(-nextNotIgnore)
                    first to 1000.0
                }
            } else if (!first.lessThan(1000)) {
                val nextNotIgnore = ts.indexOfWithoutCategory("ignore", 0)
                ts.movePositionForwardBy(nextNotIgnore)
                val second = spanishNumberLessThan1000(ts, allowOrdinal)
                if (second == null) {
                    ts.movePositionForwardBy(-nextNotIgnore)
                } else {
                    first = first.plus(second)
                    if (second.isOrdinal) {
                        return first.withOrdinal(true) to 1.0
                    }
                }
            }

            val nextNotIgnore = if (first == null) 0 else ts.indexOfWithoutCategory("ignore", 0)
            val ordinal = ts[nextNotIgnore].hasCategory("ordinal")
            if (ts[nextNotIgnore].hasCategory("multiplier")
                && (allowOrdinal || !ordinal)
                && ts[nextNotIgnore].number!!.moreThan(1000)
            ) {
                val multiplier = ts[nextNotIgnore].number!!
                val validMillardo = multiplier.integerValue() != 1_000_000_000L || first == null || first.lessThan(1000)
                if (multiplier.lessThan(lastMultiplier) && validMillardo) {
                    ts.movePositionForwardBy(nextNotIgnore + 1)
                    val value = if (first == null) {
                        multiplier.withOrdinal(ordinal)
                    } else {
                        multiplier.multiply(first).withOrdinal(ordinal)
                    }
                    return value to multiplier.integerValue().toDouble()
                }
            } else if (first != null) {
                val scale = if (first.isDecimal) first.decimalValue() else first.integerValue().toDouble()
                return first to scale
            }

            ts.position = originalPosition
            return null
        }

        @JvmStatic
        fun numberGroupLongScale(
            ts: TokenStream,
            allowOrdinal: Boolean,
            lastMultiplier: Double
        ): Number? {
            return numberGroupLongScaleWithScale(ts, allowOrdinal, lastMultiplier)?.first
        }
    }
}
