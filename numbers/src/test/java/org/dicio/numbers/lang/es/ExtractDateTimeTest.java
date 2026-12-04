package org.dicio.numbers.lang.es;

import static org.dicio.numbers.test.TestUtils.F;
import static org.dicio.numbers.test.TestUtils.T;
import static org.dicio.numbers.test.TestUtils.niceDuration;
import static org.dicio.numbers.test.TestUtils.t;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import static java.time.temporal.ChronoUnit.DAYS;
import static java.time.temporal.ChronoUnit.MONTHS;
import static java.time.temporal.ChronoUnit.SECONDS;
import static java.time.temporal.ChronoUnit.WEEKS;
import static java.time.temporal.ChronoUnit.YEARS;

import org.dicio.numbers.ParserFormatter;
import org.dicio.numbers.parser.lexer.TokenStream;
import org.dicio.numbers.test.WithTokenizerTestBase;
import org.dicio.numbers.unit.Duration;
import org.junit.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.function.Function;

public class ExtractDateTimeTest extends WithTokenizerTestBase {

    // NOTE (ES): Reference date is a Sunday.
    // Sunday, 5th of February, 2023, 9:41:12
    private static final LocalDateTime NOW = LocalDateTime.of(2023, 2, 5, 9, 41, 12, 759274821);

    @Override
    public String configFolder() {
        return "config/es-es";
    }

    // --- Helper assertion methods ---

    private void assertRelativeDurationFunction(final String s,
                                                final Duration expectedDuration,
                                                final int finalTokenStreamPosition,
                                                final Function<SpanishDateTimeExtractor, Duration> durationFunction) {
        final TokenStream ts = new TokenStream(tokenizer.tokenize(s));
        final Duration actualDuration = durationFunction.apply(new SpanishDateTimeExtractor(ts, false, NOW));
        assertNotNull("null relative duration for string \"" + s + "\"", actualDuration);
        assertEquals("wrong final token position for string \"" + s + "\"",
                finalTokenStreamPosition, ts.position);
        assertTrue("wrong relative duration for string \"" + s + "\": expected \""
                        + niceDuration(expectedDuration) + "\" but got \""
                        + niceDuration(actualDuration) + "\"",
                expectedDuration.nanos == actualDuration.nanos
                        && expectedDuration.days == actualDuration.days
                        && expectedDuration.months == actualDuration.months
                        && expectedDuration.years == actualDuration.years);
    }

    private void assertRelativeDurationFunctionNull(final String s,
                                                    final Function<SpanishDateTimeExtractor, Duration> durationFunction) {
        final TokenStream ts = new TokenStream(tokenizer.tokenize(s));
        final Duration duration = durationFunction.apply(new SpanishDateTimeExtractor(ts, false, NOW));

        if (duration != null) {
            fail("expected no relative duration (null), but got \"" + niceDuration(duration) + "\"");
        }
    }

    private <T> void assertFunction(final String s,
                                    final boolean preferMonthBeforeDay,
                                    final T expectedResult,
                                    int finalTokenStreamPosition,
                                    final Function<SpanishDateTimeExtractor, T> function) {
        final TokenStream ts = new TokenStream(tokenizer.tokenize(s));
        assertEquals("Wrong result for string \"" + s + "\"",
                expectedResult, function.apply(new SpanishDateTimeExtractor(ts, preferMonthBeforeDay, NOW)));
        assertEquals("Wrong final token position for string \"" + s + "\"",
                finalTokenStreamPosition, ts.position);
    }

    private <T> void assertFunctionNull(final String s,
                                        final boolean preferMonthBeforeDay,
                                        final Function<SpanishDateTimeExtractor, T> numberFunction) {
        assertFunction(s, preferMonthBeforeDay, null, 0, numberFunction);
    }

    // Overloads for cleaner test code
    private void assertRelativeDuration(final String s, final Duration expectedDuration, int finalTokenStreamPosition) {
        assertRelativeDurationFunction(s, expectedDuration, finalTokenStreamPosition, SpanishDateTimeExtractor::relativeDuration);
    }
    private void assertRelativeDurationNull(final String s) { assertRelativeDurationFunctionNull(s, SpanishDateTimeExtractor::relativeDuration); }
    private void assertRelativeTomorrow(final String s, final int expectedDuration, int finalTokenStreamPosition) { assertFunction(s, false, expectedDuration, finalTokenStreamPosition, SpanishDateTimeExtractor::relativeTomorrow); }
    private void assertRelativeTomorrowNull(final String s) { assertFunctionNull(s, false, SpanishDateTimeExtractor::relativeTomorrow); }
    private void assertRelativeYesterday(final String s, final int expectedDuration, int finalTokenStreamPosition) { assertFunction(s, false, expectedDuration, finalTokenStreamPosition, SpanishDateTimeExtractor::relativeYesterday); }
    private void assertRelativeYesterdayNull(final String s) { assertFunctionNull(s, false, SpanishDateTimeExtractor::relativeYesterday); }
    private void assertHour(final String s, final int expected, int finalTokenStreamPosition) { assertFunction(s, false, expected, finalTokenStreamPosition, SpanishDateTimeExtractor::hour); }
    private void assertHourNull(final String s) { assertFunctionNull(s, false, SpanishDateTimeExtractor::hour); }
    private void assertMomentOfDay(final String s, final int expected, int finalTokenStreamPosition) { assertFunction(s, false, expected, finalTokenStreamPosition, SpanishDateTimeExtractor::momentOfDay); }
    private void assertMomentOfDayNull(final String s) { assertFunctionNull(s, false, SpanishDateTimeExtractor::momentOfDay); }
    private void assertNoonMidnightLike(final String s, final int expected, int finalTokenStreamPosition) { assertFunction(s, false, expected, finalTokenStreamPosition, SpanishDateTimeExtractor::noonMidnightLike); }
    private void assertNoonMidnightLikeNull(final String s) { assertFunctionNull(s, false, SpanishDateTimeExtractor::noonMidnightLike); }
    private void assertSpecialMinute(final String s, final int expected, int finalTokenStreamPosition) { assertFunction(s, false, expected, finalTokenStreamPosition, SpanishDateTimeExtractor::specialMinute); }
    private void assertSpecialMinuteNull(final String s) { assertFunctionNull(s, false, SpanishDateTimeExtractor::specialMinute); }
    private void assertDayOfWeek(final String s, final int expected) { assertFunction(s, false, expected, 1, SpanishDateTimeExtractor::dayOfWeek); }
    private void assertDayOfWeekNull(final String s) { assertFunctionNull(s, false, SpanishDateTimeExtractor::dayOfWeek); }
    private void assertBcad(final String s, final Boolean expectedAd, int finalTokenStreamPosition) { assertFunction(s, false, expectedAd, finalTokenStreamPosition, SpanishDateTimeExtractor::bcad); }
    private void assertBcadNull(final String s) { assertFunctionNull(s, false, SpanishDateTimeExtractor::bcad); }
    private void assertDate(final String s, final boolean preferMonthBeforeDay, final LocalDate expected, int finalTokenStreamPosition) { assertFunction(s, preferMonthBeforeDay, expected, finalTokenStreamPosition, SpanishDateTimeExtractor::date); }
    private void assertDate(final String s, final LocalDate expected, int finalTokenStreamPosition) {
        assertDate(s, false, expected, finalTokenStreamPosition);
        assertDate(s, true, expected, finalTokenStreamPosition);
    }
    private void assertDateNull(final String s) {
        assertFunctionNull(s, true, SpanishDateTimeExtractor::date);
        assertFunctionNull(s, false, SpanishDateTimeExtractor::date);
    }
    private void assertTime(final String s, final LocalTime expected, int finalTokenStreamPosition) { assertFunction(s, false, expected, finalTokenStreamPosition, SpanishDateTimeExtractor::time); }
    private void assertTimeNull(final String s) { assertFunctionNull(s, false, SpanishDateTimeExtractor::time); }
    private void assertTimeWithAmpm(final String s, final LocalTime expected, int finalTokenStreamPosition) { assertFunction(s, false, expected, finalTokenStreamPosition, SpanishDateTimeExtractor::timeWithAmpm); }
    private void assertTimeWithAmpmNull(final String s) { assertFunctionNull(s, false, SpanishDateTimeExtractor::timeWithAmpm); }
    private void assertDateTime(final String s, final boolean preferMonthBeforeDay, final LocalDateTime expected, int finalTokenStreamPosition) { assertFunction(s, preferMonthBeforeDay, expected, finalTokenStreamPosition, SpanishDateTimeExtractor::dateTime); }
    private void assertDateTimeNull(final String s, final boolean preferMonthBeforeDay) { assertFunctionNull(s, preferMonthBeforeDay, SpanishDateTimeExtractor::dateTime); }

    // --- Spanish-specific tests ---

    @Test
    public void testRelativeDuration() {
        assertRelativeDuration("en dos semanas llegaré",       t(2, WEEKS), 3);
        assertRelativeDuration("hace cuatro meses",            t(-4, MONTHS), 3);
        assertRelativeDuration("un segundo después se cayó",   t(1, SECONDS), 3);
        assertRelativeDuration("dentro de un par de décadas",  t(20, YEARS), 6);
        assertRelativeDuration("nueve días antes",             t(-9, DAYS), 3);
        assertRelativeDuration("setenta años pasados",         t(-70, YEARS), 3);
        assertRelativeDuration("tres meses y dos días después",t(3, MONTHS).plus(t(2, DAYS)), 6);
    }

    @Test
    public void testRelativeDurationNull() {
        assertRelativeDurationNull("hola cómo estás");
        assertRelativeDurationNull("cuatro semestres"); // "semestre" is not a defined duration word
        assertRelativeDurationNull("sabes que en una semana"); // duration must be at the start
        assertRelativeDurationNull("y pasaron dos meses"); // same
        assertRelativeDurationNull("el día anterior"); // not a calculable duration
    }

    @Test
    public void testRelativeTomorrow() {
        assertRelativeTomorrow("mañana iremos",      1, 1);
        assertRelativeTomorrow("pasado mañana y",    2, 2);
        assertRelativeTomorrow("pasadomañana y",     2, 1);
    }

    @Test
    public void testRelativeTomorrowNull() {
        assertRelativeTomorrowNull("hola cómo estás");
        assertRelativeTomorrowNull("y mañana");
        assertRelativeTomorrowNull("el pasado mañana");
        assertRelativeTomorrowNull("ayer");
        assertRelativeTomorrowNull("hoy");
    }

    @Test
    public void testRelativeYesterday() {
        assertRelativeYesterday("ayer yo estuve",    -1, 1);
        assertRelativeYesterday("anteayer prueba",   -2, 1);
        assertRelativeYesterday("antier prueba",     -2, 1);
        assertRelativeYesterday("antes de ayer y",   -2, 3);
        assertRelativeYesterday("antes ayer y",      -2, 2);
    }

    @Test
    public void testRelativeYesterdayNull() {
        assertRelativeYesterdayNull("hola cómo estás");
        assertRelativeYesterdayNull("y ayer");
        assertRelativeYesterdayNull("el anteayer");
        assertRelativeYesterdayNull("hoy");
        assertRelativeYesterdayNull("mañana");
    }

    @Test
    public void testHour() {
        assertHour("a las ocho y treinta y seis",  8, 3);
        assertHour("veintiuna y dos",              21, 1);
        assertHour("a la una y veintiséis",        1, 3);
        assertHour("las diecisiete el",            17, 2);
        assertHour("hora trece",                   13, 2);
        assertHour("las cero y",                   0, 2);
    }

    @Test
    public void testHourNull() {
        assertHourNull("hola cómo estás");
        assertHourNull("veinticinco");
        assertHourNull("las menos dos");
        assertHourNull("a las ciento cincuenta y cuatro");
        assertHourNull("el siete");
        assertHourNull("a las horas");
        assertHourNull("y veinticuatro");
    }

    @Test
    public void testNoonMidnightLike() {
        assertNoonMidnightLike("al mediodía",    12, 2);
        assertNoonMidnightLike("medianoche",     0,  1);
        assertNoonMidnightLike("medio día",      12, 2);
        assertNoonMidnightLike("al medio día",   12, 3);
        assertNoonMidnightLike("media noche",    0,  2);
        assertNoonMidnightLike("a la media noche", 0, 4);
    }

    @Test
    public void testNoonMidnightLikeNull() {
        assertNoonMidnightLikeNull("hola cómo estás");
        assertNoonMidnightLikeNull("esta tarde y");
        assertNoonMidnightLikeNull("después de la cena");
        assertNoonMidnightLikeNull("antes del almuerzo");
        assertNoonMidnightLikeNull("mañana");
        assertNoonMidnightLikeNull("y al mediodía");
        assertNoonMidnightLikeNull("a las horas mediodía");
    }

    @Test
    public void testMomentOfDay() {
        assertMomentOfDay("a la medianoche",      0,  3);
        assertMomentOfDay("mediodía",             12, 1);
        assertMomentOfDay("medio día",            12, 2);
        assertMomentOfDay("a la media noche",     0,  4);
        assertMomentOfDay("esta tarde y",         15, 2);
        assertMomentOfDay("en la tarde",          15, 3);
        assertMomentOfDay("por la noche prueba",  21, 3);
        assertMomentOfDay("por la mañana",        9,  3);
        assertMomentOfDay("esta mañana",          9,  2);
        assertMomentOfDay("la cena",              20, 2);
        assertMomentOfDay("después de la cena",   21, 4);
        assertMomentOfDay("antes del almuerzo",   11, 3);
    }

    @Test
    public void testMomentOfDayNull() {
        assertMomentOfDayNull("hola cómo estás");
        assertMomentOfDayNull("mañana"); // bare "mañana" means tomorrow, not morning
        assertMomentOfDayNull("y a mediodía");
        assertMomentOfDayNull("a las horas cena");
        assertMomentOfDayNull("de la noche");
    }

    @Test
    public void testSpecialMinute() {
        assertSpecialMinute("y cuarto prueba",          15,  2);
        assertSpecialMinute("y media prueba",           30,  2);
        assertSpecialMinute("y un cuarto",              15,  3);
        assertSpecialMinute("y tres cuartos",           45,  3);
        assertSpecialMinute("con cuarto",               15,  2);
        assertSpecialMinute("cuarto",                   15,  1);
        assertSpecialMinute("media",                    30,  1);
        assertSpecialMinute("menos cuarto",             -15, 2);
        assertSpecialMinute("menos un cuarto",          -15, 3);
        assertSpecialMinute("menos media",              -30, 2);
        assertSpecialMinute("menos diez",               -10, 2);
        assertSpecialMinute("menos veinticinco minutos", -25, 3);
    }

    @Test
    public void testSpecialMinuteNull() {
        assertSpecialMinuteNull("hola cómo estás");
        assertSpecialMinuteNull("dos");
        assertSpecialMinuteNull("y veinticinco");
        assertSpecialMinuteNull("menos sesenta");
        assertSpecialMinuteNull("cuatro cuartos");
        assertSpecialMinuteNull("cero medios");
    }

    @Test
    public void testDayOfWeek() {
        assertDayOfWeek("lunes",           0);
        assertDayOfWeek("domingos prueba", 6);
        assertDayOfWeek("sábados",         5);
        assertDayOfWeek("sab y",           5);
        assertDayOfWeek("mar",             1);
    }

    @Test
    public void testDayOfWeekNull() {
        assertDayOfWeekNull("enero");
        assertDayOfWeekNull("hola martes");
        assertDayOfWeekNull("y vie");
    }

    @Test
    public void testBcad() {
        assertBcad("a.C. prueba",       false, 3);
        assertBcad("d.C. y",            true,  3);
        assertBcad("dc prueba",         true,  1);
        assertBcad("ac prueba",         false, 1);
        assertBcad("antes de Cristo",   false, 3);
        assertBcad("después de Cristo", true,  3);
    }

    @Test
    public void testBcadNull() {
        assertBcadNull("a.m.");
        assertBcadNull("antes de cenar");
        assertBcadNull("después de comer");
        assertBcadNull("c prueba");
    }

    @Test
    public void testDate() {
        // NOTE (ES): Default Spanish format is DD/MM/YYYY. preferMonthBeforeDay=T will test for MM/DD/YYYY.
        assertDate("04/09/4096", F, LocalDate.of(4096, 9, 4), 5);
        assertDate("04/09/4096", T, LocalDate.of(4096, 4, 9), 5);
        assertDate("13 4 2023", F, LocalDate.of(2023, 4, 13), 3);
        assertDate("seis de julio de mil novecientos noventa y cinco", LocalDate.of(1995, 7, 6), 9);
        assertDate("jueves 26 de mayo de 2022", LocalDate.of(2022, 5, 26), 6);
        assertDate("mar 26 de mayo de 2022", LocalDate.of(2022, 5, 26), 6);
        assertDate("26 de mar de 2022", LocalDate.of(2022, 3, 26), 5);
        assertDate("2 de enero del 2 a.C.", LocalDate.of(-2, 1, 2), 8);
        assertDate("doce de junio de dos mil doce a.C.", LocalDate.of(-2012, 6, 12), 10);
        assertDate("2 de enero del 2 antes de Cristo", LocalDate.of(-2, 1, 2), 8);
        assertDate("cuatrocientos setenta y seis después de Cristo", LocalDate.of(476, 1, 1), 7);
        assertDate("cuatrocientos setenta y seis d.C.", LocalDate.of(476, 1, 1), 7);
        assertDate("martes veintisiete", F, LocalDate.of(2023, 2, 27), 2);
        assertDate("lunes de noviembre", F, LocalDate.of(2023, 1, 30), 1);
        assertDate("30 de febrero", LocalDate.of(2023, 2, 28), 3);
        assertDate("31 de abril", LocalDate.of(2023, 4, 30), 3);
        assertDate("30 de febrero de 2024", LocalDate.of(2024, 2, 29), 5);
    }

    @Test
    public void testDateNull() {
        assertDateNull("hola cómo estás");
        assertDateNull("soy martes");
        assertDateNull("y dos mil quince");
        assertDateNull("del dos de mayo");
        assertDateNull("mañana");
        assertDateNull("1000000000");
    }

    @Test
    public void testTime() {
        assertTime("13:28:33 prueba",                        LocalTime.of(13, 28, 33), 3);
        assertTime("mediodía y cuarto",                      LocalTime.of(12, 15, 0),  3);
        assertTime("medio día y cuarto",                     LocalTime.of(12, 15, 0),  4);
        assertTime("a las catorce",                          LocalTime.of(14, 0,  0),  3);
        assertTime("las ocho en punto",                      LocalTime.of(8,  0,  0),  4);
        assertTime("medianoche y doce",                      LocalTime.of(0,  12, 0),  3);
        assertTime("las veintitrés y cincuenta y un minutos", LocalTime.of(23, 51, 0), 7);
        assertTime("las cinco y media",                      LocalTime.of(5,  30, 0),  4);
        assertTime("las seis menos cuarto",                  LocalTime.of(5,  45, 0),  4);
        assertTime("las seis menos diez",                    LocalTime.of(5,  50, 0),  4);
        assertTime("un cuarto para las seis",                LocalTime.of(5,  45, 0),  5);
        assertTime("cuarto para las seis",                   LocalTime.of(5,  45, 0),  4);
        assertTime("diez para las seis",                     LocalTime.of(5,  50, 0),  4);
        assertTime("veinte minutos para las tres",           LocalTime.of(2,  40, 0),  5);
    }

    @Test
    public void testTimeNull() {
        assertTimeNull("hola cómo estás");
        assertTimeNull("sesenta y uno");
        assertTimeNull("30:59");
        assertTimeNull("menos dieciséis");
        assertTimeNull("cuatro millones");
        assertTimeNull("tarde");
    }

    @Test
    public void testTimeWithAmpm() {
        assertTimeWithAmpm("11:28:33 pm test",                LocalTime.of(23, 28, 33), 4);
        assertTimeWithAmpm("a las dos de la mañana",          LocalTime.of(2,  0,  0),  6);
        assertTimeWithAmpm("tres y treinta y ocho de la tarde", LocalTime.of(15, 38, 0), 8);
        assertTimeWithAmpm("noche",                           LocalTime.of(21, 0,  0),  1);
        assertTimeWithAmpm("tarde a las cuatro y tres",       LocalTime.of(16, 3,  0),  6);
        assertTimeWithAmpm("12 am",                           LocalTime.of(0,  0,  0),  2);
        assertTimeWithAmpm("12 pm",                           LocalTime.of(12, 0,  0),  2);
        assertTimeWithAmpm("doce de la noche",                LocalTime.of(0,  0,  0),  4);
        assertTimeWithAmpm("las doce y media de la noche",    LocalTime.of(0,  30, 0),  7);
        assertTimeWithAmpm("las doce de la madrugada",        LocalTime.of(0,  0,  0),  5);
        assertTimeWithAmpm("las doce del mediodía",           LocalTime.of(12, 0,  0),  4);
        assertTimeWithAmpm("la una menos cuarto de la tarde", LocalTime.of(12, 45, 0),  7);
        assertTimeWithAmpm("la una menos cuarto de la madrugada", LocalTime.of(0, 45, 0), 7);
        assertTimeWithAmpm("un cuarto para las seis de la tarde", LocalTime.of(17, 45, 0), 8);
        assertTimeWithAmpm("las veinticuatro de la noche",    LocalTime.of(0,  0,  0),  5);
        assertTimeWithAmpm("Por la mañana",                   LocalTime.of(9,  0,  0),  3);
        assertTimeWithAmpm("Por la tarde",                    LocalTime.of(15, 0,  0),  3);
        assertTimeWithAmpm("A la medianoche",                 LocalTime.of(0,  0,  0),  3);
        assertTimeWithAmpm("por la tarde a la una menos cuarto", LocalTime.of(12, 45, 0), 8);
        assertTimeWithAmpm("por la tarde un cuarto para la una", LocalTime.of(12, 45, 0), 8);
    }

    @Test
    public void testTimeWithAmpmNull() {
        assertTimeWithAmpmNull("hola cómo estás");
        assertTimeWithAmpmNull("sesenta y uno");
        assertTimeWithAmpmNull("30:59");
        assertTimeWithAmpmNull("menos dieciséis");
        assertTimeWithAmpmNull("cuatro millones");
    }

    @Test
    public void testDateTime() {
        // NOTE (ES): All expected values are calculated from NOW (Sun, Feb 5, 2023 09:41:12).
        assertDateTime("mañana a las 12:45", F, LocalDateTime.of(2023, 2,  6, 12, 45, 0), 5);
        assertDateTime("a las ocho mañana", F, LocalDateTime.of(2023, 2, 6, 8, 0, 0), 4);
        assertDateTime("a las ocho de la mañana", F, LocalDateTime.of(2023, 2, 5, 8, 0, 0), 6);
        assertDateTime("26/12/2003 19:18:59", F, LocalDateTime.of(2003, 12, 26, 19, 18, 59), 8);
        assertDateTime("19:18:59 26/12/2003 test", F, LocalDateTime.of(2003, 12, 26, 19, 18, 59), 8);
        assertDateTime("05/07/2003 1:2:3", F, LocalDateTime.of(2003, 7, 5, 1, 2, 3), 8); // Standard Spanish DD/MM
        assertDateTime("05/07/2003 1:2:3", T, LocalDateTime.of(2003, 5, 7, 1, 2, 3), 8); // preferMonthBeforeDay MM/DD
        assertDateTime("próximo viernes a las veintidós en punto", F, LocalDateTime.of(2023, 2, 10, 22, 0, 0), 7);
        assertDateTime("ayer por la tarde a las cinco menos cuarto", F, LocalDateTime.of(2023, 2, 4, 16, 45, 0), 9);
        assertDateTime("dentro de tres días por la noche a las once", F, LocalDateTime.of(2023, 2, 8, 23, 0, 0), 10);
        assertDateTime("pasado mañana por la mañana", F, LocalDateTime.of(2023, 2, 7, 9, 0, 0), 5);
        assertDateTime("mañana por la mañana", F, LocalDateTime.of(2023, 2, 6, 9, 0, 0), 4);
        assertDateTime("mañana en la tarde", F, LocalDateTime.of(2023, 2, 6, 15, 0, 0), 4);
        assertDateTime("antes de ayer por la tarde", F, LocalDateTime.of(2023, 2, 3, 15, 0, 0), 6);
        assertDateTime("domingo a las 2:45 p.m.", F, LocalDateTime.of(2023, 2, 5, 14, 45, 0), 8);
        assertDateTime("hace dos días al atardecer", F, LocalDateTime.of(2023, 2, 3, 18, 0, 0), 5);
        assertDateTime("siete de noviembre de 193 a.C.", T, NOW.withYear(-193).withMonth(11).withDayOfMonth(7), 8);
        assertDateTime("siete de noviembre de 193 antes de Cristo", T, NOW.withYear(-193).withMonth(11).withDayOfMonth(7), 8);
        assertDateTime("30 de febrero", F, NOW.withMonth(2).withDayOfMonth(28), 3);
    }

    @Test
    public void testDateTimeNull() {
        assertDateTimeNull("hola cómo estás", F);
        assertDateTimeNull("prueba veintiuno de enero después de cenar", F);
        assertDateTimeNull("menos un milisegundo", F);
    }

    @Test
    public void testNumberParserExtractDateTime() {
        // NOTE (ES): This tests the top-level ParserFormatter class.
        final ParserFormatter npf = new ParserFormatter(null, new SpanishParser());
        assertNull(npf.extractDateTime("hola cómo estás").parseFirst());
        assertEquals(NOW.minusDays(30).withHour(14).withMinute(39).withSecond(0).withNano(0),
                npf.extractDateTime("2:39 p.m. hace treinta días").now(NOW).parseFirst());
        assertEquals(NOW.plusMinutes(3).plusSeconds(46),
                npf.extractDateTime("dentro de tres minutos y cuarenta y seis segundos").now(NOW).parseFirst());

        assertEquals(NOW.withYear(3).withMonth(2).withDayOfMonth(1),
                npf.extractDateTime("1 2/3").preferMonthBeforeDay(false).now(NOW).parseFirst());
        assertEquals(NOW.withYear(3).withMonth(1).withDayOfMonth(2),
                npf.extractDateTime("1.2,3").preferMonthBeforeDay(true).now(NOW).parseFirst());
    }
}
