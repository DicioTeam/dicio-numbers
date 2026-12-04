package org.dicio.numbers.lang.es;

import static org.dicio.numbers.test.TestUtils.DAY;
import static org.dicio.numbers.test.TestUtils.F;
import static org.dicio.numbers.test.TestUtils.HOUR;
import static org.dicio.numbers.test.TestUtils.MILLIS;
import static org.dicio.numbers.test.TestUtils.MINUTE;
import static org.dicio.numbers.test.TestUtils.T;
import static org.dicio.numbers.test.TestUtils.YEAR;
import static org.dicio.numbers.test.TestUtils.n;
import static org.dicio.numbers.test.TestUtils.t;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.dicio.numbers.ParserFormatter;
import org.dicio.numbers.parser.Parser;
import org.dicio.numbers.parser.param.ExtractDateTimeParams;
import org.dicio.numbers.parser.param.ExtractDurationParams;
import org.dicio.numbers.parser.param.ExtractNumberParams;
import org.dicio.numbers.parser.param.ParserParams;
import org.dicio.numbers.parser.param.ParserParamsTestBase;
import org.dicio.numbers.unit.Duration;
import org.dicio.numbers.unit.Number;
import org.junit.BeforeClass;
import org.junit.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class ParserParamsTest extends ParserParamsTestBase {

    @Override
    protected Parser numberParser() {
        return new SpanishParser();
    }

    protected void assertNumberFirst(final String s, final boolean preferOrdinal, final boolean integerOnly, final Number expectedResult) {
        assertNumberFirst(s, true, preferOrdinal, integerOnly, expectedResult);
    }

    protected void assertNumberFirstIfInteger(final String s, final boolean preferOrdinal, final boolean integerOnly, final Long expectedResult) {
        assertNumberFirstIfInteger(s, true, preferOrdinal, integerOnly, expectedResult);
    }

    protected void assertNumberMixedWithText(final String s, final boolean preferOrdinal, final boolean integerOnly, final Object... expectedResults) {
        assertNumberMixedWithText(s, true, preferOrdinal, integerOnly, expectedResults);
    }

    @SuppressWarnings("unchecked")
    protected void assertNumberPossibleIntervals(final String s, final boolean preferOrdinal, final boolean integerOnly, final ParserParams.MatchedRange<Number>... expectedRanges) {
        assertNumberPossibleIntervals(s, true, preferOrdinal, integerOnly, expectedRanges);
    }

    protected void assertDurationFirst(final String s, final java.time.Duration expectedResult) {
        assertDurationFirst(s, true, expectedResult);
    }

    protected void assertDurationMixedWithText(final String s, final Object... expectedResults) {
        assertDurationMixedWithText(s, true, expectedResults);
    }

    @SuppressWarnings("unchecked")
    protected void assertDurationPossibleIntervals(final String s, final ParserParams.MatchedRange<java.time.Duration>... expectedRanges) {
        assertDurationPossibleIntervals(s, true, expectedRanges);
    }


    // used in timeout tests below: they are built separately so they don't contribute to timeout
    private static String longNumberMixedWithText;
    private static int partsOfLongNumberMixedWithText;
    private static String durationStressTest;
    private static int partsOfDurationStressTest;
    private static String dateTimeStressTest;
    private static int partsOfDateTimeStressTest;

    @BeforeClass
    public static void setupLongNumberMixedWithText() {
        final ParserFormatter npf = new ParserFormatter(new SpanishFormatter(), null);
        final List<String> strings = new ArrayList<>();
        for (int i = 0; i < 1100000000;) {
            if (i < 2200) {
                ++i; // test all numbers from 0 to 2200 (also tests years!)
            } else if (i < 1000000) {
                i += 1207;
            } else {
                i += 299527; // roughly 10000 iterations
            }

            final double num = (i % 4 == 0) ? (1.0 / i) : i;
            strings.add(npf.pronounceNumber(num).places(0).get()); // not ordinal
            strings.add(npf.pronounceNumber(num).places(0).ordinal(T).get()); // ordinal
            strings.add(npf.niceNumber(num).speech(false).get()); // not speech
            strings.add(npf.niceNumber(num).speech(true).get()); // speech
            strings.add(String.valueOf(num));
            strings.add(i % 2 == 0 ? " hola " : " de ");
            strings.add(i % 2 == 0 ? "inválido" : "un centésimo");
            strings.add(i % 2 == 0 ? " y " : " un ");
            strings.add(i % 2 == 0 ? "," : " ; ");
            strings.add("-++-+--+-+-");
            strings.add(i % 2 == 0 ? " más " : " menos ");
        }
        Collections.shuffle(strings, new Random(42));
        partsOfLongNumberMixedWithText = strings.size();
        longNumberMixedWithText = String.join("", strings);
    }

    @BeforeClass
    public static void setupDurationStressTest() {
        final List<String> durationStressTestList = Collections.nCopies(30, List.of(
                ",ciento veinte nanosegundos ",
                ",siete mil doscientos treinta y cinco nanosegundos ",
                " 12 microsegundos ", " cinco milisegundos;", " veinticuatro segundos ",
                " treinta y dos minutos ",
                " cinco horas ", " un par de años ", " década ", " cinco siglos "
        )).stream().flatMap(List::stream).toList();
        Collections.shuffle(new ArrayList<>(durationStressTestList), new Random(42));
        partsOfDurationStressTest = durationStressTestList.size();
        durationStressTest = String.join("", durationStressTestList);
    }

    @BeforeClass
    public static void setupDateStressTest() {
        final List<String> dateTimeStressTestList = Collections.nCopies(10000, List.of(
                ",miércoles ", ",el duodécimo ", " junio ", " 10 ", " 290 ", " 2026 ",
                " 9 ", " 13 ", " veinticuatro ", " doce ", " de julio ", " al almuerzo ", " a ",
                " mediodía ", "10:28", " 9:1 ", ":", " 09:18 ", " veintidós minutos ",
                " cinco horas ", " un par de años ", " década ", " cinco siglos ",
                " 12 microsegundos ", " cinco milisegundos;"
        )).stream().flatMap(List::stream).toList();
        Collections.shuffle(new ArrayList<>(dateTimeStressTestList), new Random(42));
        partsOfDateTimeStressTest = dateTimeStressTestList.size();
        dateTimeStressTest = String.join("", dateTimeStressTestList);
    }


    @Test
    public void testNumberFirst() {
        assertNumberFirst("36 doceavos de manzana",         T, F, n(3, F));
        assertNumberFirst("36 doceavos de manzana",         T, T, n(36, F));
        assertNumberFirst("soy realmente el ciento octavo", F, F, n(12.5, F));
        assertNumberFirst("soy realmente el ciento octavo", F, T, n(108, T));
        assertNumberFirst("soy realmente el ciento octavo", T, F, n(108, T));
        assertNumberFirst("soy realmente el ciento octavo", T, T, n(108, T));
        assertNumberFirst("son 10/20",                     F, F, n(0.5, F));
        assertNumberFirst("son 10/20",                     F, T, n(10, F));
        assertNumberFirst("es medio",                      T, F, n(0.5, F));
        assertNumberFirst("es medio",                      T, T, null);
        assertNumberFirst("un",                            F, F, n(1, F));
        assertNumberFirst("cualquier",                     F, F, null);
        assertNumberFirst("y cualquier",                   T, F, null);

        // Long scale: "mil novecientos sesenta y cuatro trillones" is valid (1964 * 10^18)
        assertNumberFirst("es mil novecientos sesenta y cuatro trillonésimas", F, F, n(1964e-18, F));
        assertNumberFirst("es mil novecientos sesenta y cuatro trillonésimas", F, T, n(1964e18, T));
        assertNumberFirst("es mil novecientos sesenta y cuatro trillonésimas", T, F, n(1964e18, T));
        assertNumberFirst("es mil novecientos sesenta y cuatro trillones",     T, F, n(1964e18, F));
    }

    @Test
    public void testNumberFirstIfInteger() {
        assertNumberFirstIfInteger("son diez centésimos ok?", F, F, null);
        assertNumberFirstIfInteger("son diez centésimos ok?", F, T, 10L);
        assertNumberFirstIfInteger("es medio",                F, F, null);
        assertNumberFirstIfInteger("es medio",                T, T, null);
        assertNumberFirstIfInteger("dos medios",              T, F, 1L);
        assertNumberFirstIfInteger("dos medios",              T, T, 2L);
    }

    @Test
    public void testNumberMixedWithText() {
        assertNumberMixedWithText("un milmillonésimo y mil seiscientos noventa y cuatro", F, F, n(1.0 / 1000000000.0, F), " y ", n(1694, F));
        assertNumberMixedWithText("un milmillonésimo y mil seiscientos noventa y cuatro", F, T, n(1000000000, T), " y ", n(1694, F));
        assertNumberMixedWithText(" hola  qué tal!, 3/5 o cuatro séptimos?", F, F, " hola  qué tal!, ", n(3.0 / 5.0, F), " o ", n(4.0 / 7.0, F), "?");
        assertNumberMixedWithText(" hola  qué tal!, cuatro séptimos o 3/5?", T, F, " hola  qué tal!, ", n(4.0 / 7.0, F), " o ", n(3.0 / 5.0, F), "?");
        assertNumberMixedWithText(" hola  qué tal!, cuatro séptimos o 3/5?", T, T, " hola  qué tal!, ", n(4, F), " ", n(7, T), " o ", n(3, F), "/", n(5, F), "?");
        assertNumberMixedWithText("tres billonésimo más dos",                T, F, n(3000000000000L, T), " ", n(2, F));
        assertNumberMixedWithText("un billón o mil seiscientos sesenta y cuatro", F, F, n(1000000000000L, F), " o ", n(1664, F));
        assertNumberMixedWithText("dos billonésimas menos cincuenta y ocho", T, F, n(2000000000000L, T), " ", n(-58, F));
        assertNumberMixedWithText("nueve milmillonésimas por once",          F, F, n(9e-9, F), " por ", n(11, F));
        assertNumberMixedWithText("nueve milmillonésimas por once",          F, T, n(9000000000L, T), " por ", n(11, F));
        assertNumberMixedWithText("tres mitades, no once cuartos",           T, F, n(1.5, F), ", no ", n(2.75, F));
        assertNumberMixedWithText("tres mitades, no once cuartos",           T, T, n(3, F), " mitades, no ", n(11, F), " ", n(4, T));
        assertNumberMixedWithText("seis pares es igual a una docena ",       T, F, n(12, F), " es igual a ", n(12, F), " ");
        assertNumberMixedWithText("seis pares es igual a una docena ",       T, T, n(12, F), " es igual a ", n(12, F), " ");
        assertNumberMixedWithText("dos docenas no son una centena",          T, F, n(24, F), " no son ", n(100, F));
        assertNumberMixedWithText("6 trillonésimos de una tarta",            T, F, n(6000000000000000000L, T), " de ", n(1, F), " tarta");
        assertNumberMixedWithText("6 trillonésimos de una tarta",            F, T, n(6000000000000000000L, T), " de ", n(1, F), " tarta");
        assertNumberMixedWithText("6 trillonésimos de una tarta",            F, F, n(6e-18, F), " de ", n(1, F), " tarta");
        assertNumberMixedWithText("El trillonésimo",                         F, F, "El ", n(1000000000000000000L, T));
        assertNumberMixedWithText("Un trillonésimo",                         F, F, n(1e-18, F));
        assertNumberMixedWithText("Un trillonésimo",                         F, T, n(1000000000000000000L, T));
        assertNumberMixedWithText("Un billón",                               T, F, n(1000000000000L, F));
        assertNumberMixedWithText("Gana seis a cero ",                       T, T, "Gana ", n(6, F), " a ", n(0, F), " ");
        assertNumberMixedWithText("dos medios",                              F, F, n(1, F));
        assertNumberMixedWithText("dos medios",                              T, T, n(2, F), " medios");
    }

    @Test
    public void testNumberMixedWithTextCompound() {
        assertNumberMixedWithText("mil milmillonésimos y milseiscientos noventa y cuatro",      F, F, n(1000.0 / 1000000000.0, F), " y ", n(1694, F));
        assertNumberMixedWithText("vigésimo tercero menos cincuenta y ocho veintinueveavos",       T, F, n(23, T), " ", n(-2, F));
        assertNumberMixedWithText("noventa y seis veinticuatroavos más ciento dieciséis",     F, F, n(4, F), " ", n(116, F));
        assertNumberMixedWithText("noventa y nueve coma uno uno cero cuatro tres coma cero uno",   T, F, n(99.11043, F), " coma ", n(0, F), " ", n(1, F));
        assertNumberMixedWithText("veinticinco docenas tres cuartos coma veintidós",               T, F, n(300, F), " ", n(3.0 / 4.0, F), " coma ", n(22, F));
        assertNumberMixedWithText("medias parejas",                                                T, F, n(0.5, F), " ", n(2, F));
        assertNumberMixedWithText("Tengo veintitrés años",                                         F, F, "Tengo ", n(23, F), " años");
    }

    @Test(timeout = 10000)
    public void testNumberMixedWithTextPerformance() {
        assertEquals(73667, partsOfLongNumberMixedWithText);
        assertTrue(longNumberMixedWithText.length() > 1_000_000);

        for (int i = 0; i < (1 << 2); ++i) {
            final List<Object> objects = new ExtractNumberParams(numberParser(), longNumberMixedWithText)
                    .integerOnly(i % 2 == 1).preferOrdinal((i / 2) % 2 == 1)
                    .parseMixedWithText();
            assertTrue(objects.size() / ((double) partsOfLongNumberMixedWithText) > 0.7);
        }
    }

    @SuppressWarnings("unchecked")
    @Test
    public void testNumberPossibleIntervals() {
        assertNumberPossibleIntervals("no tiene ningún número", F, F);
        assertNumberPossibleIntervals(" & uno coma dos tres % ", T, F,
                range(3, 20, n(1.23), T), range(3, 15, n(1.2), F), range(3, 6, n(1), F),
                range(12, 15, n(2), F),
                range(16, 22, n(3 / 100.0), T), range(16, 20, n(3), F),
                range(21, 22, n(1 / 100.0), F));

        assertNumberPossibleIntervals("mil trillonésimos", F, F,
                range(0, 17, n(1e-15), T), range(0, 3, n(1000), F),
                range(4, 17, n(1000000000000000000L, T), F));
        assertNumberPossibleIntervals("mil trillonésimos", T, F,
                range(0, 17, n(1e21, T), T), range(0, 3, n(1000), F),
                range(4, 17, n(1000000000000000000L, T), F));
        assertNumberPossibleIntervals("mil trillonésimos", F, T,
                range(0, 17, n(1e21, T), T), range(0, 3, n(1000), F),
                range(4, 17, n(1000000000000000000L, T), F));
    }

    @Test(timeout = 15000)
    public void testNumberPossibleIntervalsPerformance() {
        for (int i = 0; i < (1 << 2); ++i) {
            final List<ParserParams.MatchedRange<Number>> objects = new ExtractNumberParams(numberParser(), longNumberMixedWithText)
                    .integerOnly(i % 2 == 1).preferOrdinal((i / 2) % 2 == 1)
                    .parsePossibleIntervals();
            final double ratio = objects.size() / ((double) partsOfLongNumberMixedWithText);
            assertTrue("Expected ratio > 5, got " + ratio, ratio > 5);
        }
    }

    @Test
    public void testDurationFirst() {
        assertDurationFirst("Pon un temporizador de dos minutos y mil millones de nanosegundos", t(2 * MINUTE + 1)); // 10^9 ns = 1s
        assertDurationFirst("Pon un temporizador de treinta segundos y dos minutos prueba", t(2 * MINUTE + 30));
        assertDurationFirst("sabes que hace dos años no son mil millones de días", t(2 * YEAR));
    }

    @Test
    public void testDurationMixedWithText() {
        assertDurationMixedWithText("2ns y cuatro horas mientras seis milisegundos.", t(4 * HOUR, 2), " mientras ", t(0, 6 * MILLIS), ".");
        assertDurationMixedWithText("sabes que hace dos años no son mil millones de días", "sabes que hace ", t(2 * YEAR), " no son ", t(1000000000L * DAY));
    }

    @SuppressWarnings("unchecked")
    @Test
    public void testDurationPossibleIntervals() {
        assertDurationPossibleIntervals("hace un par de minutos y veintisiete segundos",
                range(5, 45, t(147), T), range(5, 22, t(120), F),
                range(8, 45, t(147), F), range(8, 22, t(120), F),
                range(15, 45, t(87), F), range(15, 22, t(60), F),
                range(25, 45, t(27), F), range(37, 45, t(1), F));
        assertDurationPossibleIntervals("2ns y cuatro horas mientras seis milisegundos.",
                range(0, 18, t(4 * HOUR, 2), T), range(0, 3, t(0, 2), F),
                range(6, 18, t(4 * HOUR), F), range(13, 18, t(HOUR), F),
                range(28, 45, t(0, 6 * MILLIS), T), range(33, 45, t(0, MILLIS), F));
    }

    @Test(timeout = 28000)
    public void testDurationPossibleIntervalsPerformance() {
        assertEquals(300, partsOfDurationStressTest);
        assertTrue(durationStressTest.length() > 5000);

        for (int i = 0; i < 2; ++i) {
            final List<ParserParams.MatchedRange<Duration>> objects = new ExtractDurationParams(numberParser(), durationStressTest)
                    .shortScale(i % 2 == 1)
                    .parsePossibleIntervals();
            final double ratio = objects.size() / ((double) partsOfDurationStressTest);
            assertTrue("Expected ratio > 50, got " + ratio, ratio > 50);
        }
    }

    @Test
    public void testDateTimeFirst() {
        assertDateTimeFirst("cuando en mil novecientos ochenta había", LocalDateTime.of(1, 2, 3, 4, 5, 6), LocalDateTime.of(1980, 1, 1, 4, 5, 6));
        assertDateTimeFirst("hace dos días era abril?", LocalDateTime.of(2015, 5, 4, 3, 2, 1), LocalDateTime.of(2015, 5, 2, 3, 2, 1));
        assertDateTimeFirst("cuando vie 14 jul del 2017 a las 3:32:00 y después del almuerzo.", LocalDateTime.of(1, 2, 3, 4, 5, 6), LocalDateTime.of(2017, 7, 14, 15, 32, 0));
    }

    @Test
    public void testDateTimeMixedWithText() {
        assertDateTimeMixedWithText("en 1612, no hace diez años!", LocalDateTime.of(1, 2, 3, 4, 5, 6), "en ", LocalDateTime.of(1612, 1, 1, 4, 5, 6), ", no ", LocalDateTime.of(-9, 2, 3, 4, 5, 6), "!");
        assertDateTimeMixedWithText("vie 14 jul del 2017 a las 3:32:00 era después del almuerzo", LocalDateTime.of(9, 8, 7, 6, 5, 4), LocalDateTime.of(2017, 7, 14, 3, 32, 0), " era ", LocalDateTime.of(9, 8, 7, 13, 0, 0));
    }

    @SuppressWarnings("unchecked")
    @Test
    public void testDateTimePossibleIntervals() {
        assertDateTimePossibleIntervals("en 1612, no diez años atrás!", LocalDateTime.of(1, 2, 3, 4, 5, 6),
                range(3,  7,  LocalDateTime.of(1612, 1,  1, 4, 5, 6), T),
                range(12, 27, LocalDateTime.of(-9,   2,  3, 4, 5, 6), T),
                range(12, 16, LocalDateTime.of(1,    2, 10, 4, 5, 6), F),
                range(17, 27, LocalDateTime.of(0,    2,  3, 4, 5, 6), F));
        assertDateTimePossibleIntervals("vie 14 jul del 2017 a las 3:32:00 era después del almuerzo", LocalDateTime.of(2026, 2, 24, 6, 5, 4),
                range(0,  33, LocalDateTime.of(2017, 7, 14,  3, 32, 0), T),
                range(0,  30, LocalDateTime.of(2017, 7, 14,  3, 32, 0), F),
                range(0,  27, LocalDateTime.of(2017, 7, 14,  3,  0, 0), F),
                range(0,  19, LocalDateTime.of(2017, 7, 14,  6,  5, 4), F),
                range(0,  10, LocalDateTime.of(2026, 7, 14,  6,  5, 4), F),
                range(0,  6,  LocalDateTime.of(2026, 2, 14,  6,  5, 4), F),
                range(0,  3,  LocalDateTime.of(2026, 2, 27,  6,  5, 4), F),
                range(4,  33, LocalDateTime.of(2017, 7, 14,  3, 32, 0), F),
                range(4,  30, LocalDateTime.of(2017, 7, 14,  3, 32, 0), F),
                range(4,  27, LocalDateTime.of(2017, 7, 14,  3,  0, 0), F),
                range(4,  19, LocalDateTime.of(2017, 7, 14,  6,  5, 4), F),
                range(4,  10, LocalDateTime.of(2026, 7, 14,  6,  5, 4), F),
                range(4,  6,  LocalDateTime.of(2026, 2, 14,  6,  5, 4), F),
                range(7,  33, LocalDateTime.of(2017, 7,  1,  3, 32, 0), F),
                range(7,  30, LocalDateTime.of(2017, 7,  1,  3, 32, 0), F),
                range(7,  27, LocalDateTime.of(2017, 7,  1,  3,  0, 0), F),
                range(7,  19, LocalDateTime.of(2017, 7,  1,  6,  5, 4), F),
                range(7,  10, LocalDateTime.of(2026, 7,  1,  6,  5, 4), F),
                range(15, 33, LocalDateTime.of(2017, 1,  1,  3, 32, 0), F),
                range(15, 30, LocalDateTime.of(2017, 1,  1,  3, 32, 0), F),
                range(15, 27, LocalDateTime.of(2017, 1,  1,  3,  0, 0), F),
                range(15, 19, LocalDateTime.of(2017, 1,  1,  6,  5, 4), F),
                range(20, 33, LocalDateTime.of(2026, 2, 24,  3, 32, 0), F),
                range(20, 30, LocalDateTime.of(2026, 2, 24,  3, 32, 0), F),
                range(20, 27, LocalDateTime.of(2026, 2, 24,  3,  0, 0), F),
                range(22, 33, LocalDateTime.of(2026, 2, 24,  3, 32, 0), F),
                range(22, 30, LocalDateTime.of(2026, 2, 24,  3, 32, 0), F),
                range(22, 27, LocalDateTime.of(2026, 2, 24,  3,  0, 0), F),
                range(26, 33, LocalDateTime.of(2026, 2, 24,  3, 32, 0), F),
                range(26, 30, LocalDateTime.of(2026, 2, 24,  3, 32, 0), F),
                range(26, 27, LocalDateTime.of(2026, 2,  3,  6,  5, 4), F),
                range(28, 33, LocalDateTime.of(32,   1,  1,  0,  0, 0), F),
                range(28, 30, LocalDateTime.of(32,   1,  1,  6,  5, 4), F),
                range(31, 33, LocalDateTime.of(0,    1,  1,  6,  5, 4), F),
                range(38, 58, LocalDateTime.of(2026, 2, 24, 13,  0, 0), T),
                range(50, 58, LocalDateTime.of(2026, 2, 24, 12,  0, 0), F));
    }

    @Test(timeout = 36000)
    public void testDateTimePossibleIntervalsPerformance() {
        assertEquals(250000, partsOfDateTimeStressTest);
        assertTrue(dateTimeStressTest.length() > 2_000_000);

        for (int i = 0; i < 2; ++i) {
            final List<ParserParams.MatchedRange<LocalDateTime>> objects = new ExtractDateTimeParams(numberParser(), dateTimeStressTest)
                    .shortScale(i % 2 == 1)
                    .parsePossibleIntervals();
            assertTrue(objects.size() / ((double) partsOfDateTimeStressTest) > 4);
        }
    }
}
