package org.dicio.numbers.lang.es

import org.dicio.numbers.parser.lexer.TokenStream
import org.dicio.numbers.unit.Duration
import org.dicio.numbers.util.DateTimeExtractorUtils
import org.dicio.numbers.util.DurationExtractorUtils
import org.dicio.numbers.util.NumberExtractorUtils
import org.dicio.numbers.util.Utils
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit

class SpanishDateTimeExtractor internal constructor(
    private val ts: TokenStream,
    private val preferMonthBeforeDay: Boolean, // Added parameter to match English functionality
    private val now: LocalDateTime
) {
    private val numberExtractor = SpanishNumberExtractor(ts)
    private val durationExtractor = DurationExtractorUtils(ts, numberExtractor::numberNoOrdinal)
    private val dateTimeExtractor = DateTimeExtractorUtils(ts, now, this::extractIntegerInRange)

    private fun extractIntegerInRange(fromInclusive: Int, toInclusive: Int, allowOrdinal: Boolean = false): Int? {
        // disallow fraction as / should be treated as a day/month/year separator
        return NumberExtractorUtils.extractOneIntegerInRange(
            ts, fromInclusive, toInclusive
        ) { NumberExtractorUtils.signBeforeNumber(ts) { numberExtractor.numberInteger(allowOrdinal) } }
    }


    fun dateTime(): LocalDateTime? {
        // first try preferring having a date first, then try with time first
        return ts.firstWhichUsesMostTokens({ dateTime(false) }, { dateTime(true) })
    }

    private fun dateTime(timeFirst: Boolean): LocalDateTime? {
        var date: LocalDate? = null
        var time: LocalTime? = null

        if (!timeFirst) {
            // first try with special days, since duration-related words might be used
            date = relativeSpecialDay()

            if (date == null) {
                // then try with duration, since otherwise numbers would be interpreted as date days
                val duration = Utils.firstNotNull(this::relativeDuration, dateTimeExtractor::relativeMonthDuration)
                if (duration == null) {
                    // no normal relative duration found: finally try extracting a date normally
                    date = date()
                } else if (duration.nanos == 0L && duration.days != 0L) {
                    // duration contains a specified day and no specified time, so a time can follow
                    date = duration.applyAsOffsetToDateTime(now).toLocalDate()
                } else if (duration.nanos != 0L && duration.days == 0L && duration.months == 0L && duration.years == 0L) {
                    // duration contains a specified time, so a date could follow
                    time = duration.applyAsOffsetToDateTime(now).toLocalTime()
                } else {
                    // duration contains mixed date&time, or has units >=month, nothing can follow
                    return duration.applyAsOffsetToDateTime(now)
                }
            }
        }

        if (time == null) {
            time = ts.tryOrSkipDateTimeIgnore(date != null) { this.timeWithAmpm() }
        }

        if (date == null && time != null) {
            // try to extract a date after the time
            val originalPosition = ts.position
            val duration = ts.tryOrSkipDateTimeIgnore(true) { this.relativeDuration() }
            if (duration == null) {
                date = ts.tryOrSkipDateTimeIgnore(true) { Utils.firstNotNull(this::relativeSpecialDay, this::date) }
            } else if (duration.nanos == 0L && duration.days != 0L) {
                date = duration.applyAsOffsetToDateTime(now).toLocalDate()
            } else {
                ts.position = originalPosition
            }
        }

        return if (date == null) {
            time?.atDate(now.toLocalDate())
        } else {
            time?.let { date.atTime(it) } ?: date.atTime(now.toLocalTime())
        }
    }

    fun timeWithAmpm(): LocalTime? {
        val timeAndBorrow = timeWithBorrow()
        var time = timeAndBorrow?.first
        var borrowedFromOne = timeAndBorrow?.second ?: false
        val pm: Boolean?
        var isNight = false
        if (time == null) {
            // if there is no time, maybe there is a moment of day (not am/pm though) preceding?
            val momentOfDay = momentOfDay() ?: return null
            val precededTimeAndBorrow = ts.tryOrSkipDateTimeIgnore(true) { this.timeWithBorrow() }
            time = precededTimeAndBorrow?.first
            borrowedFromOne = precededTimeAndBorrow?.second ?: false
            if (time == null) {
                // found moment of day without a specific time
                return LocalTime.of(momentOfDay, 0)
            } else {
                // use moment of day before time to determine am/pm
                pm = DateTimeExtractorUtils.isMomentOfDayPm(momentOfDay)
                isNight = (momentOfDay == 21)
            }
        } else {
            // found a time, now look for am/pm or a moment of day
            var matchedPm: Boolean? = null
            val found = ts.tryOrSkipDateTimeIgnore(true) {
                val ampmVal = dateTimeExtractor.ampm()
                if (ampmVal != null) {
                    matchedPm = ampmVal
                    true
                } else {
                    val mod = momentOfDay()
                    if (mod != null) {
                        matchedPm = DateTimeExtractorUtils.isMomentOfDayPm(mod)
                        isNight = (mod == 21)
                        true
                    } else {
                        null
                    }
                }
            }
            pm = if (found != null) matchedPm else null
        }

        if (pm != null) {
            if (time.hour == 0) {
                if (borrowedFromOne && pm && !isNight) {
                    // e.g. "la una menos cuarto de la tarde" -> 12:45
                    time = time.withHour(12)
                }
            } else if ((!pm || isNight) && time.hour == 12) {
                // "12 am", "doce de la noche", "doce de la madrugada" -> midnight (00:xx)
                time = time.withHour(0)
            } else if (pm && !DateTimeExtractorUtils.isMomentOfDayPm(time.hour)) {
                // time must be in the afternoon, but time is not already, correct it
                time = time.withHour((time.hour + 12) % DateTimeExtractorUtils.HOURS_IN_DAY)
            }
        }
        return time
    }

    fun time(): LocalTime? = timeWithBorrow()?.first

    private fun timeWithBorrow(): Pair<LocalTime, Boolean>? {
        val originalPosition = ts.position
        val preSpecial = preSpecialMinute()

        val hour = Utils.firstNotNull(this::noonMidnightLike, this::hour)
        if (hour == null) {
            ts.position = originalPosition
            return null
        }

        if (preSpecial != null) {
            return LocalTime.of(
                (hour + DateTimeExtractorUtils.HOURS_IN_DAY - 1) % DateTimeExtractorUtils.HOURS_IN_DAY,
                60 + preSpecial
            ) to (hour == 1)
        }

        var result = LocalTime.of(hour, 0)

        // Handle "en punto" (o'clock)
        if (ts[0].isValue("en") && ts[1].isValue("punto")) {
            ts.movePositionForwardBy(2)
            return result to false
        }

        val postSpecial = specialMinute()
        if (postSpecial != null) {
            return if (postSpecial < 0) {
                LocalTime.of(
                    (hour + DateTimeExtractorUtils.HOURS_IN_DAY - 1) % DateTimeExtractorUtils.HOURS_IN_DAY,
                    60 + postSpecial
                ) to (hour == 1)
            } else {
                LocalTime.of(hour, postSpecial) to false
            }
        }

        val minute = ts.tryOrSkipDateTimeIgnore(true) { dateTimeExtractor.minute() }
        if (minute == null) return result to false

        result = result.withMinute(minute)
        val second = ts.tryOrSkipDateTimeIgnore(true) { dateTimeExtractor.second() }

        return (second?.let { result.withSecond(it) } ?: result) to false
    }

    fun date(): LocalDate? {
        var result = now.toLocalDate()

        val dayOfWeek = dayOfWeek()
        val firstNum = ts.tryOrSkipDateTimeIgnore(
            dayOfWeek != null
        ) { extractIntegerInRange(1, 31, true) }

        if (firstNum == null && dayOfWeek != null) {
            // TODO maybe enforce the date to be in the future?
            return result.plus((dayOfWeek - result.dayOfWeek.ordinal).toLong(), ChronoUnit.DAYS)
        }

        val monthName = ts.tryOrSkipDateTimeIgnore(
            firstNum != null
        ) { dateTimeExtractor.monthName() }

        val targetMonth: Int
        val targetDay: Int
        if (monthName == null) {
            if (firstNum == null) {
                targetMonth = 1
                targetDay = 1
            } else {
                val secondNumMax = if (firstNum <= 12) 31 else 12
                val secondNum = ts.tryOrSkipDateTimeIgnore(
                    true
                ) { extractIntegerInRange(1, secondNumMax, true) }

                if (secondNum == null) {
                    return if (preferMonthBeforeDay && firstNum <= 12) {
                        result.withMonth(1).withDayOfMonth(1).withMonth(firstNum)
                    } else {
                        val originalMonth = result.month.value // avoid withDayOfMonth failing on shorter months
                        result.withMonth(1).withDayOfMonth(firstNum).withMonth(originalMonth)
                    }
                } else {
                    if ((preferMonthBeforeDay || secondNum > 12) && firstNum <= 12) {
                        targetMonth = firstNum
                        targetDay = secondNum
                    } else {
                        targetMonth = secondNum
                        targetDay = firstNum
                    }
                }
            }
        } else {
            targetMonth = monthName
            targetDay = if (firstNum == null) {
                ts.tryOrSkipDateTimeIgnore(true) { extractIntegerInRange(1, 31, true) } ?: 1
            } else {
                firstNum
            }
        }
        val dayOrMonthFound = firstNum != null || monthName != null

        val posBeforeYear = ts.position
        var bcad = ts.tryOrSkipDateTimeIgnore(dayOrMonthFound) { this.bcad() }
        val year = ts.tryOrSkipDateTimeIgnore(
            dayOrMonthFound && bcad == null
        ) { extractIntegerInRange(0, 999999999) }

        if (year == null) {
            ts.position = posBeforeYear
            return if (dayOrMonthFound) {
                result.withMonth(1).withDayOfMonth(targetDay).withMonth(targetMonth)
            } else {
                null
            }
        }

        if (bcad == null) {
            bcad = this.bcad()
        }
        // Apply year before month/day so leap-year dates like "30 de febrero de 2024" coerce to Feb 29,
        // while still setting month=1 before day so DateTimeException is never thrown.
        return result
            .withYear(year * (if (bcad == null || bcad) 1 else -1))
            .withMonth(1)
            .withDayOfMonth(targetDay)
            .withMonth(targetMonth)
    }

    fun bcad(): Boolean? {
        val bcad = dateTimeExtractor.bcad()
        if (bcad != null) {
            return bcad
        }
        val originalPosition = ts.position
        val result = if (ts[0].hasCategory("bcad_before")) {
            false
        } else if (ts[0].hasCategory("bcad_after")) {
            true
        } else {
            return null
        }
        if (ts[1].isValue("de") && ts[2].hasCategory("bcad_identifier")) {
            ts.movePositionForwardBy(3)
            return result
        }
        ts.position = originalPosition
        return null
    }

    fun dayOfWeek(): Int? {
        // Spanish context: "mar" is ambiguous for "martes" (Tuesday) and "marzo" (March).
        // This logic is correct and mirrors the Italian version's ambiguity.
        if (ts[0].isValue("mar")) {
            ts.movePositionForwardBy(1)
            return 1 // Tuesday
        } else {
            return dateTimeExtractor.dayOfWeek()
        }
    }

    fun preSpecialMinute(): Int? {
        val originalPosition = ts.position
        val minutes: Int = if (ts[0].isValue("cuarto")) {
            ts.movePositionForwardBy(1)
            15
        } else {
            val number = numberExtractor.numberNoOrdinal()
            if (number != null && number.isDecimal && number.decimalValue() > 0.0 && number.decimalValue() < 1.0) {
                Utils.roundToInt(number.decimalValue() * 60)
            } else if (number != null && number.isInteger && number.integerValue() in 1..59) {
                if (ts[0].asDurationToken?.durationCategory == "1 MINUTES") {
                    ts.movePositionForwardBy(1)
                }
                number.integerValue().toInt()
            } else {
                ts.position = originalPosition
                return null
            }
        }

        if (ts[0].hasCategory("special_minute_before")) {
            ts.movePositionForwardBy(1)
            return -minutes
        }

        ts.position = originalPosition
        return null
    }

    fun specialMinute(): Int? {
        val originalPosition = ts.position

        val isMinus = ts[0].isValue("menos")
        val isPlus = ts[0].isValue("y") || ts[0].isValue("con")
        if (isMinus || isPlus) {
            ts.movePositionForwardBy(1)
        }

        if (ts[0].isValue("cuarto")) {
            ts.movePositionForwardBy(1)
            return if (isMinus) -15 else 15
        }

        val number = numberExtractor.numberNoOrdinal()
        if (number != null && number.isDecimal && number.decimalValue() > 0.0 && number.decimalValue() < 1.0) {
            val mins = Utils.roundToInt(number.decimalValue() * 60)
            return if (isMinus) -mins else mins
        } else if (isMinus && number != null && number.isInteger && number.integerValue() in 1..59) {
            if (ts[0].asDurationToken?.durationCategory == "1 MINUTES") {
                ts.movePositionForwardBy(1)
            }
            return -number.integerValue().toInt()
        }

        ts.position = originalPosition
        return null
    }

    fun noonMidnightLike(): Int? = noonMidnightLikeOrMomentOfDay("noon_midnight_like")

    fun momentOfDay(): Int? = noonMidnightLikeOrMomentOfDay("moment_of_day")

    private fun noonMidnightLikeOrMomentOfDay(category: String): Int? {
        val originalPosition = ts.position
        var hadPreSpecialHour = false
        var relativeIndicator = 0 // 0 = not found, otherwise the sign, +1 or -1
        if (ts[0].hasCategory("pre_special_hour")) {
            hadPreSpecialHour = true
            if (ts[0].hasCategory("pre_relative_indicator")) {
                relativeIndicator = if (ts[0].hasCategory("negative")) -1 else 1
                ts.movePositionForwardBy(ts.indexOfWithoutCategory("date_time_ignore", 1))
            } else {
                val isAOrPor = ts[0].isValue("a") || ts[0].isValue("por")
                ts.movePositionForwardBy(1)
                if (isAOrPor
                    && (ts[0].isValue("el") || ts[0].isValue("la") || ts[0].isValue("los") || ts[0].isValue("las"))
                ) {
                    ts.movePositionForwardBy(1)
                }
            }
        } else if (ts[0].isValue("en")
            && (ts[1].isValue("el") || ts[1].isValue("la") || ts[1].isValue("los") || ts[1].isValue("las"))
        ) {
            hadPreSpecialHour = true
            ts.movePositionForwardBy(2)
        }

        if (ts[0].hasCategory(category)) {
            if (ts[0].hasCategory("tomorrow") && !hadPreSpecialHour) {
                // Bare "mañana" means tomorrow (via relativeTomorrow), not morning
                ts.position = originalPosition
                return null
            }
            // e.g. mediodía, tarde, noche, mañana (after pre_special_hour / en la)
            ts.movePositionForwardBy(1)
            return (ts[-1].number!!.integerValue().toInt() + DateTimeExtractorUtils.HOURS_IN_DAY + relativeIndicator) % DateTimeExtractorUtils.HOURS_IN_DAY
        }

        if ((ts[0].isValue("medio") || ts[0].isValue("medios"))
            && (ts[1].isValue("día") || ts[1].isValue("dia") || ts[1].isValue("días") || ts[1].isValue("dias"))
        ) {
            ts.movePositionForwardBy(2)
            return (12 + DateTimeExtractorUtils.HOURS_IN_DAY + relativeIndicator) % DateTimeExtractorUtils.HOURS_IN_DAY
        }
        if ((ts[0].isValue("media") || ts[0].isValue("medias"))
            && (ts[1].isValue("noche") || ts[1].isValue("noches"))
        ) {
            ts.movePositionForwardBy(2)
            return (DateTimeExtractorUtils.HOURS_IN_DAY + relativeIndicator) % DateTimeExtractorUtils.HOURS_IN_DAY
        }

        ts.position = originalPosition
        return null
    }

    fun hour(): Int? {
        val originalPosition = ts.position
        // skip words that usually come before hours, e.g. "a las", "hora"
        ts.movePositionForwardBy(ts.indexOfWithoutCategory("pre_hour", 0))

        val number = extractIntegerInRange(0, DateTimeExtractorUtils.HOURS_IN_DAY)
        if (number == null) {
            ts.position = originalPosition
            return null
        }
        return number % DateTimeExtractorUtils.HOURS_IN_DAY // transform 24 into 0
    }

    private fun relativeSpecialDay(): LocalDate? {
        val days = Utils.firstNotNull(
            this::relativeYesterday,
            dateTimeExtractor::relativeToday,
            this::relativeTomorrow,
            dateTimeExtractor::relativeDayOfWeekDuration
        )
        return days?.let { now.toLocalDate().plusDays(it.toLong()) }
    }

    fun relativeYesterday(): Int? {
        if (ts[0].hasCategory("day_before_yesterday")) {
            ts.movePositionForwardBy(1)
            return -2
        }
        if (ts[0].isValue("antes")) {
            if (ts[1].isValue("de") && ts[2].hasCategory("yesterday")) {
                ts.movePositionForwardBy(3)
                return -2
            }
            if (ts[1].hasCategory("yesterday")) {
                ts.movePositionForwardBy(2)
                return -2
            }
        }
        if (ts[0].hasCategory("yesterday")) {
            ts.movePositionForwardBy(1)
            return -1
        }
        return null
    }

    fun relativeTomorrow(): Int? {
        if (ts[0].hasCategory("day_after_tomorrow")) {
            ts.movePositionForwardBy(1)
            return 2
        }
        if (ts[0].isValue("pasado") && ts[1].hasCategory("tomorrow")) {
            ts.movePositionForwardBy(2)
            return 2
        }
        if (ts[0].hasCategory("tomorrow")) {
            ts.movePositionForwardBy(1)
            return 1
        }
        return null
    }

    fun relativeDuration(): Duration? {
        // Spanish context: Handles "hace [duration]" (ago) and "[duration] después" (later).
        return dateTimeExtractor.relativeIndicatorDuration(
            durationExtractor::duration,
            { duration -> duration.multiply(-1) }
        )
    }
}
