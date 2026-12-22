package org.dicio.numbers.lang.fr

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

/**
 * French date and time extraction. Relies on the category-based [DateTimeExtractorUtils] and
 * French word categories defined in `config/fr-fr/tokenizer.json`.
 */
class FrenchDateTimeExtractor internal constructor(
    private val ts: TokenStream,
    private val now: LocalDateTime
) {
    private val numberExtractor = FrenchNumberExtractor(ts)
    private val durationExtractor = DurationExtractorUtils(ts, numberExtractor::numberNoOrdinal)
    private val dateTimeExtractor = DateTimeExtractorUtils(ts, now, this::extractIntegerInRange)

    private fun extractIntegerInRange(fromInclusive: Int, toInclusive: Int): Int? {
        // disallow fraction as / should be treated as a day/month/year separator
        return NumberExtractorUtils.extractOneIntegerInRange(
            ts, fromInclusive, toInclusive
        ) { NumberExtractorUtils.signBeforeNumber(ts) { numberExtractor.numberInteger(false) } }
    }

    fun dateTime(): LocalDateTime? {
        return ts.firstWhichUsesMostTokens({ dateTime(false) }, { dateTime(true) })
    }

    private fun dateTime(timeFirst: Boolean): LocalDateTime? {
        var date: LocalDate? = null
        var time: LocalTime? = null

        if (!timeFirst) {
            date = relativeSpecialDay()

            if (date == null) {
                val duration = Utils.firstNotNull(
                    this::relativeDuration,
                    dateTimeExtractor::relativeMonthDuration
                )
                if (duration == null) {
                    date = date()
                } else if (duration.nanos == 0L && duration.days != 0L) {
                    date = duration.applyAsOffsetToDateTime(now).toLocalDate()
                } else if (duration.nanos != 0L && duration.days == 0L
                    && duration.months == 0L && duration.years == 0L
                ) {
                    time = duration.applyAsOffsetToDateTime(now).toLocalTime()
                } else {
                    return duration.applyAsOffsetToDateTime(now)
                }
            }
        }

        if (time == null) {
            time = ts.tryOrSkipDateTimeIgnore(date != null) { this.timeWithAmpm() }
        }

        if (date == null && time != null) {
            val originalPosition = ts.position
            val duration = ts.tryOrSkipDateTimeIgnore(true) { this.relativeDuration() }
            if (duration == null) {
                date = ts.tryOrSkipDateTimeIgnore(true) {
                    Utils.firstNotNull(this::relativeSpecialDay, this::date)
                }
            } else if (duration.nanos == 0L && duration.days != 0L) {
                date = duration.applyAsOffsetToDateTime(now).toLocalDate()
            } else {
                ts.position = originalPosition
            }
        }

        return if (date == null) {
            time?.atDate(now.toLocalDate())
        } else {
            if (time == null) date.atTime(now.toLocalTime()) else date.atTime(time)
        }
    }

    fun timeWithAmpm(): LocalTime? {
        var time = time()
        val pm: Boolean?
        if (time == null) {
            val momentOfDay = momentOfDay() ?: return null

            time = ts.tryOrSkipDateTimeIgnore(true) { this.time() }
            if (time == null) {
                return LocalTime.of(momentOfDay, 0)
            } else {
                pm = DateTimeExtractorUtils.isMomentOfDayPm(momentOfDay)
            }
        } else {
            pm = ts.tryOrSkipDateTimeIgnore(true) {
                Utils.firstNotNull<Boolean?>(
                    dateTimeExtractor::ampm,
                    { momentOfDay()?.let(DateTimeExtractorUtils::isMomentOfDayPm) }
                )
            }
        }

        if (time.hour != 0 && pm != null) {
            if (pm && !DateTimeExtractorUtils.isMomentOfDayPm(time.hour)) {
                time = time.withHour((time.hour + 12) % DateTimeExtractorUtils.HOURS_IN_DAY)
            }
        }
        return time
    }

    fun time(): LocalTime? {
        val hour = Utils.firstNotNull(this::noonMidnightLike, this::hour) ?: return null
        var result = LocalTime.of(hour, 0)

        val minute = ts.tryOrSkipDateTimeIgnore(true) {
            Utils.firstNotNull(
                this::specialMinute,
                this::quarterOrHalfMinute,
                dateTimeExtractor::minute
            )
        } ?: return result
        result = result.withMinute(minute)

        val second = ts.tryOrSkipDateTimeIgnore(true) { dateTimeExtractor.second() }
            ?: return result
        return result.withSecond(second)
    }

    /**
     * French tells the minutes after the hour with "et quart" (15), "et demie" (30) or
     * "et trois quarts" (45), e.g. "trois heures et demie" = 3:30.
     */
    private fun quarterOrHalfMinute(): Int? {
        val originalPosition = ts.position
        when (ts[0].asDurationToken?.durationCategory) {
            "15 MINUTES" -> {
                ts.movePositionForwardBy(1)
                return 15
            }
            "30 MINUTES" -> {
                ts.movePositionForwardBy(1)
                return 30
            }
        }
        val quarters = extractIntegerInRange(1, 3)
        if (quarters != null && ts[0].asDurationToken?.durationCategory == "15 MINUTES") {
            ts.movePositionForwardBy(1)
            return quarters * 15
        }
        ts.position = originalPosition
        return null
    }

    fun date(): LocalDate? {
        var result = now.toLocalDate()

        val dayOfWeek = dateTimeExtractor.dayOfWeek()
        val day = ts.tryOrSkipDateTimeIgnore(
            dayOfWeek != null
        ) { dayOfMonth() }

        val originalMonth = result.month.value
        if (day == null) {
            if (dayOfWeek != null) {
                val daysAhead = (dayOfWeek - result.dayOfWeek.ordinal +
                        DateTimeExtractorUtils.DAYS_IN_WEEK) % DateTimeExtractorUtils.DAYS_IN_WEEK
                return result.plus(daysAhead.toLong(), ChronoUnit.DAYS)
            }
            result = result.withMonth(1).withDayOfMonth(1)
        } else {
            result = result.withMonth(1).withDayOfMonth(day)
        }

        // a numeric month only makes sense after a day, e.g. "14/5/2021"
        val month = ts.tryOrSkipDateTimeIgnore(day != null) {
            if (day == null) dateTimeExtractor.monthName()
            else Utils.firstNotNull(dateTimeExtractor::monthName, { extractIntegerInRange(1, 12) })
        }
        if (month == null) {
            if (day != null) {
                result = result.withMonth(originalMonth)
                return result
            }
            return null
        } else {
            result = result.withMonth(month)
        }

        // a spoken French year is at least "mille" (1000); this avoids reading an hour after
        // "à" as a year in e.g. "samedi 14 mai à quinze heures trente"
        val year = ts.tryOrSkipDateTimeIgnore(true) {
            extractIntegerInRange(1000, 999999999)
        } ?: return result

        val bcad = dateTimeExtractor.bcad()
        return result.withYear(year * (if (bcad == null || bcad) 1 else -1))
    }

    /**
     * A day of month must look like one: be ordinal ("premier mai", "14e mai") or be followed by a
     * month ("14 mai"), otherwise "à quinze heures" would be misread as a date.
     */
    private fun dayOfMonth(): Int? {
        val originalPosition = ts.position
        val number = numberExtractor.numberInteger(true)
        if (number == null || !number.isInteger || number.integerValue() < 1
            || number.integerValue() > 31
        ) {
            ts.position = originalPosition
            return null
        }
        if (number.isOrdinal) {
            return number.integerValue().toInt()
        }
        if (ts[ts.indexOfWithoutCategory("date_time_ignore", 0)].hasCategory("month_name")) {
            return number.integerValue().toInt()
        }
        ts.position = originalPosition
        return null
    }

    fun specialMinute(): Int? {
        val originalPosition = ts.position
        val number = numberExtractor.numberNoOrdinal()
        if (number != null && number.isDecimal && number.decimalValue() > 0.0
            && number.decimalValue() < 1.0
        ) {
            return Utils.roundToInt(number.decimalValue() * 60)
        }
        ts.position = originalPosition
        return null
    }

    fun noonMidnightLike(): Int? {
        return noonMidnightLikeOrMomentOfDay("noon_midnight_like")
    }

    fun momentOfDay(): Int? {
        return noonMidnightLikeOrMomentOfDay("moment_of_day")
    }

    private fun noonMidnightLikeOrMomentOfDay(category: String): Int? {
        val originalPosition = ts.position

        var relativeIndicator = 0 // 0 = not found, +1 or -1
        if (ts[0].hasCategory("pre_special_hour")) {
            if (ts[0].hasCategory("pre_relative_indicator")) {
                relativeIndicator = if (ts[0].hasCategory("negative")) -1 else 1
                ts.movePositionForwardBy(ts.indexOfWithoutCategory("date_time_ignore", 1))
            } else {
                ts.movePositionForwardBy(1)
            }
        }

        if (ts[0].hasCategory(category)) {
            ts.movePositionForwardBy(1)
            return (ts[-1].number!!.integerValue().toInt() +
                    DateTimeExtractorUtils.HOURS_IN_DAY + relativeIndicator) %
                    DateTimeExtractorUtils.HOURS_IN_DAY
        }

        ts.position = originalPosition
        return null
    }

    fun hour(): Int? {
        val originalPosition = ts.position

        // skip words that usually come before hours, e.g. "a", "à", "heure"
        ts.movePositionForwardBy(ts.indexOfWithoutCategory("pre_hour", 0))

        val number = extractIntegerInRange(0, DateTimeExtractorUtils.HOURS_IN_DAY)
        if (number == null) {
            ts.position = originalPosition
            return null
        }
        return number % DateTimeExtractorUtils.HOURS_IN_DAY
    }

    private fun relativeSpecialDay(): LocalDate? {
        val days = Utils.firstNotNull(
            this::relativeYesterday,
            dateTimeExtractor::relativeToday,
            this::relativeTomorrow,
            dateTimeExtractor::relativeDayOfWeekDuration
        ) ?: return null
        return now.toLocalDate().plusDays(days.toLong())
    }

    fun relativeYesterday(): Int? {
        val originalPosition = ts.position
        var dayCount = 0
        while (ts[0].hasCategory("yesterday_adder")) {
            ++dayCount
            ts.movePositionForwardBy(ts.indexOfWithoutCategory("date_time_ignore", 1))
        }
        if (!ts[0].hasCategory("yesterday")) {
            ts.position = originalPosition
            return null
        }
        ts.movePositionForwardBy(1)
        ++dayCount
        return -dayCount
    }

    fun relativeTomorrow(): Int? {
        val originalPosition = ts.position
        var dayCount = 0
        while (ts[0].hasCategory("tomorrow_adder")) {
            ++dayCount
            ts.movePositionForwardBy(ts.indexOfWithoutCategory("date_time_ignore", 1))
        }
        if (!ts[0].hasCategory("tomorrow")) {
            ts.position = originalPosition
            return null
        }
        ts.movePositionForwardBy(1)
        ++dayCount
        return dayCount
    }

    fun relativeDuration(): Duration? {
        return dateTimeExtractor.relativeIndicatorDuration(
            { durationExtractor.duration() },
            { duration -> duration.multiply(-1) }
        )
    }
}
