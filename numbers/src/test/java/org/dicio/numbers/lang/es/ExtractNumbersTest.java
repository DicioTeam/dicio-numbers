package org.dicio.numbers.lang.es;

import org.dicio.numbers.ParserFormatter;
import org.dicio.numbers.parser.lexer.TokenStream;
import org.dicio.numbers.test.WithTokenizerTestBase;
import org.dicio.numbers.unit.Number;
import org.junit.Test;

import java.util.function.BiFunction;

import static org.dicio.numbers.test.TestUtils.F;
import static org.dicio.numbers.test.TestUtils.T;
import static org.dicio.numbers.test.TestUtils.n;
import static org.dicio.numbers.test.TestUtils.numberDeduceType;
import static org.junit.Assert.*;

public class ExtractNumbersTest extends WithTokenizerTestBase {

    @Override
    public String configFolder() {
        return "config/es-es";
    }

    private void assertNumberFunction(final String s,
                                      final Number value,
                                      final int finalTokenStreamPosition,
                                      final BiFunction<SpanishNumberExtractor, TokenStream, Number> numberFunction) {
        final TokenStream ts = new TokenStream(tokenizer.tokenize(s));
        final Number number = numberFunction.apply(new SpanishNumberExtractor(ts), ts);
        assertEquals("wrong value for string \"" + s + "\"", value, number);
        assertEquals("wrong final token position for number " + (value != null ? value.toString() : "null"), finalTokenStreamPosition,
                ts.position);
    }

    private void assertNumberFunctionNull(final String s,
                                          final BiFunction<SpanishNumberExtractor, TokenStream, Number> numberFunction) {
        assertNumberFunction(s, null, 0, numberFunction);
    }

    private void assertNumberGroupLongScale(final String s, final boolean allowOrdinal, final double lastMultiplier, final double value, final boolean isOrdinal, final int finalTokenStreamPosition) {
        assertNumberFunction(s, numberDeduceType(value).withOrdinal(isOrdinal), finalTokenStreamPosition,
                (enp, ts) -> SpanishNumberExtractor.numberGroupLongScale(ts, allowOrdinal, lastMultiplier));
    }

    private void assertNumberGroupLongScaleNull(final String s, final boolean allowOrdinal, final double lastMultiplier) {
        assertNumberFunctionNull(s, (enp, ts) -> SpanishNumberExtractor.numberGroupLongScale(ts, allowOrdinal, lastMultiplier));
    }

    private void assertNumberInteger(final String s, final boolean allowOrdinal, final double value, final boolean isOrdinal, final int finalTokenStreamPosition) {
        assertNumberFunction(s, numberDeduceType(value).withOrdinal(isOrdinal), finalTokenStreamPosition,
                (enp, ts) -> enp.numberInteger(allowOrdinal));
    }

    private void assertNumberIntegerNull(final String s, final boolean allowOrdinal) {
        assertNumberFunctionNull(s, (enp, ts) -> enp.numberInteger(allowOrdinal));
    }

    private void assertNumberPoint(final String s, final boolean allowOrdinal, final double value, final boolean isOrdinal, final int finalTokenStreamPosition) {
        assertNumberFunction(s, numberDeduceType(value).withOrdinal(isOrdinal),
                finalTokenStreamPosition, (enp, ts) -> enp.numberPoint(allowOrdinal));
    }

    private void assertNumberPointNull(final String s, final boolean allowOrdinal) {
        assertNumberFunctionNull(s, (enp, ts) -> enp.numberPoint(allowOrdinal));
    }

    private void assertNumberSignPoint(final String s, final boolean allowOrdinal, final double value, final boolean isOrdinal, final int finalTokenStreamPosition) {
        assertNumberFunction(s, numberDeduceType(value).withOrdinal(isOrdinal),
                finalTokenStreamPosition, (enp, ts) -> enp.numberSignPoint(allowOrdinal));
    }

    private void assertNumberSignPointNull(final String s, final boolean allowOrdinal) {
        assertNumberFunctionNull(s, (enp, ts) -> enp.numberSignPoint(allowOrdinal));
    }

    private void assertNumberMustBeInteger(final String s, final double value, final boolean isOrdinal, final int finalTokenStreamPosition) {
        assertNumberFunction(s, numberDeduceType(value).withOrdinal(isOrdinal),
                finalTokenStreamPosition, (enp, ts) -> enp.numberMustBeInteger());
    }

    private void assertNumberMustBeIntegerNull(final String s) {
        assertNumberFunctionNull(s, (enp, ts) -> enp.numberMustBeInteger());
    }

    private void assertDivideByDenominatorIfPossible(final String s, final Number startingNumber, final Number value, final int finalTokenStreamPosition) {
        assertNumberFunction(s, value, finalTokenStreamPosition,
                (enp, ts) -> enp.divideByDenominatorIfPossible(startingNumber));
    }

    // --- Long scale group tests ---

    @Test
    public void testNumberGroupLongScale() {
        assertNumberGroupLongScale("ciento veinte millones", F, 1e9, 120e6, F, 3);
        assertNumberGroupLongScale("sesenta y tres billones", F, 1e18, 63e12, F, 4);
        assertNumberGroupLongScale("dos mil millones", F, 1e12, 2e9, F, 3);
        assertNumberGroupLongScale("ciento sesenta y cuatro mil millones", F, 1e12, 164e9, F, 6);
        assertNumberGroupLongScale("mil billones", F, 1e18, 1e15, F, 2);
        assertNumberGroupLongScale("tres mil seis", T, 1e9, 3006, F, 3);
        assertNumberGroupLongScale("572 millones", F, 1e9, 572e6, F, 2);
        assertNumberGroupLongScale("572012 billones", F, 1e18, 572012e12, F, 2);
        assertNumberGroupLongScale("un millón", T, 1e9, 1e6, F, 2);
        assertNumberGroupLongScale("ciento noventa y uno", F, 1e6, 191, F, 4);
    }

    @Test
    public void testNumberGroupLongScaleOrdinal() {
        assertNumberGroupLongScale("setecientos sesenta y cuatro millonésimo", T, 1e9, 764e6, T, 5);
        assertNumberGroupLongScale("setecientos sesenta y cuatro millonésimo", F, 1e9, 764, F, 4);
        assertNumberGroupLongScale("setecientos sesenta y cuatro millonésimo", F, 1e6, 764, F, 4);
        assertNumberGroupLongScale("quinto billonésimo", T, 1e9, 5, T, 1);
        assertNumberGroupLongScale("diecinueve centésimo", T, 1e9, 19, F, 1);
        assertNumberGroupLongScale("milésimo vigésimo quinto", T, 1e9, 1025, T, 3);
        assertNumberGroupLongScaleNull("setecientos sesenta y cuatro millonésimo", T, 1000);
        assertNumberGroupLongScaleNull("duodécimo milésimo", F, 1e9);
    }

    @Test
    public void testNumberGroupLongScaleNull() {
        assertNumberGroupLongScaleNull("", T, 1e9);
        assertNumberGroupLongScaleNull("hola", F, 1e6);
        assertNumberGroupLongScaleNull("hola como estas", T, 1e6);
        assertNumberGroupLongScaleNull("5000000", T, 1e9);
        assertNumberGroupLongScaleNull("ciento seis", F, 999);
        assertNumberGroupLongScaleNull("doce", T, 0);
        assertNumberGroupLongScaleNull("siete billones", F, 1e6);
        assertNumberGroupLongScaleNull("nueve mil uno", T, 1000);
        assertNumberGroupLongScaleNull("ocho millones de personas", F, 1e6);
        assertNumberGroupLongScaleNull(" diez ", T, 1e6);
    }

    // --- Spanish-specific number tests ---

    @Test
    public void testNumberInteger() {
        assertNumberInteger("veinticinco billones, ciento sesenta y cuatro mil millones, siete mil diecinueve", F, 25164000007019L, F, 13);
        assertNumberInteger("mil millones", F, 1000000000L, F, 2);
        assertNumberInteger("dos mil millones", F, 2000000000L, F, 3);
        assertNumberInteger("dos mil millones, tres millones", F, 2000000000L, F, 3);
        assertNumberInteger("mil billones", F, 1000000000000000L, F, 2);
        assertNumberInteger("dos trillones", F, 2e18, F, 2);
        assertNumberInteger("dos mil ciento noventa y uno", F, 2191, F, 6);
        assertNumberInteger("novecientos diez", T, 910, F, 2);
        assertNumberInteger("dos millones", F, 2000000, F, 2);
        assertNumberInteger("un millón", F, 1000000, F, 2);
        assertNumberInteger("mil diez", T, 1010, F, 2);
        assertNumberInteger("1234567890123", T, 1234567890123L, F, 1);
        assertNumberInteger("seiscientos cincuenta y cuatro y", F, 654, F, 4);
        assertNumberInteger("ciento cuatro,", F, 104, F, 2);
        assertNumberInteger("nueve mil, tres millones", T, 9003000000L, F, 5);
        assertNumberInteger("dos millones, tres billones", T, 2000000L, F, 2);
        // "a", "-", "con" are NOT in ignore:
        assertNumberInteger("veinte a cinco", F, 20, F, 1);
        assertNumberInteger("veinte - cinco", F, 20, F, 1);
        assertNumberInteger("treinta con cinco", F, 30, F, 1);
    }

    @Test
    public void testNumberIntegerOrdinal() {
        assertNumberInteger("vigésimo quinto", T, 25, T, 2);
        assertNumberInteger("vigesimoquinto", T, 25, T, 2);
        assertNumberInteger("centésimo decimotercero", T, 113, T, 2);
        assertNumberInteger("septingentésimo vigésimo cuarto", T, 724, T, 3);
        assertNumberInteger("milésimo vigésimo quinto", T, 1025, T, 3);
        assertNumberInteger("milésimo", T, 1000, T, 1);
        assertNumberInteger("ciento cuatro mil, seis billonésimo", T, 104006e12, T, 6);
        assertNumberInteger("543789º", T, 543789, T, 2);
        assertNumberInteger("1er", T, 1, T, 2);
        assertNumberInteger("3ª", T, 3, T, 2);
        assertNumberInteger("75.483.543ro", T, 75483543, T, 6);
        assertNumberIntegerNull("2938ro", F);
        assertNumberInteger("3 o 5", T, 3, F, 1);
    }

    @Test
    public void testNumberIntegerThousandSeparator() {
        assertNumberInteger("1.000", T, 1000, F, 3);
        assertNumberInteger("23.001", T, 23001, F, 3);
        assertNumberInteger("19.123", T, 19123, F, 3);
        assertNumberInteger("un 167.42", F, 1, F, 1);
        assertNumberInteger("167.42", F, 167, F, 1);
        assertNumberInteger("0.500", F, 0, F, 1);
        assertNumberInteger("1.234.023.054, hola", F, 1234023054, F, 7);
        assertNumberInteger("67.104.23", T, 67104, F, 3);
    }

    @Test
    public void testNumberIntegerComposition() {
        assertNumberInteger("veinte y uno mil", F, 21000, F, 4);
        assertNumberInteger("veintiún mil", F, 21000, F, 2);
        assertNumberInteger("doscientos mil", F, 200000, F, 2);
        assertNumberInteger("doscientas mil", F, 200000, F, 2);
        assertNumberInteger("trescientos treinta y tres mil trescientos treinta y tres", F, 333333, F, 9);
        assertNumberInteger("un millón un", F, 1000001, F, 3);
    }

    private int tokensInFormattedString(final String formatted) {
        int tokensInFormatted = 0;
        if (!formatted.isEmpty()) {
            tokensInFormatted = 1;
            for (char c : formatted.toCharArray()) {
                if (c == ' ' || c == ',') {
                    tokensInFormatted++;
                }
            }
        }
        return tokensInFormatted;
    }

    @Test
    public void testNumberIntegerWithFormatter() {
        final ParserFormatter npf = new ParserFormatter(new SpanishFormatter(), null);
        for (int i = 0; i < 2000000;) {
            if (i < 2200) i++;
            else if (i < 100000) i += 1207;
            else i += 299527;

            String formatted = npf.pronounceNumber(i).places(0).get();
            int tokensInFormatted = tokensInFormattedString(formatted);
            assertNumberInteger(formatted, T, i, F, tokensInFormatted);

            formatted = npf.pronounceNumber(i).places(0).ordinal(T).get();
            tokensInFormatted = tokensInFormattedString(formatted);
            assertNumberInteger(formatted, T, i, T, tokensInFormatted);
        }
    }

    @Test(timeout = 2000)
    public void testNumberIntegerPerformance() {
        final ParserFormatter npf = new ParserFormatter(new SpanishFormatter(), null);
        final long startingValue = 54378960497L;
        for (long i = startingValue; i < startingValue + 10000; ++i) {
            String formatted = npf.pronounceNumber(i).places(0).get();
            int tokensInFormatted = tokensInFormattedString(formatted);
            assertNumberInteger(formatted, T, i, F, tokensInFormatted);

            formatted = npf.pronounceNumber(i).places(0).ordinal(true).get();
            tokensInFormatted = tokensInFormattedString(formatted);
            assertNumberInteger(formatted, T, i, T, tokensInFormatted);
        }
    }

    @Test
    public void testNumberIntegerNull() {
        assertNumberIntegerNull("", T);
        assertNumberIntegerNull("hola cómo estás", F);
        assertNumberIntegerNull(", y", T);
        assertNumberIntegerNull(", 123.485 y", T);
        assertNumberIntegerNull("y 123", F);
        assertNumberIntegerNull(" un mil ", T);
    }

    @Test
    public void testNumberPoint() {
        assertNumberPoint("mil quinientos setenta y cuatro coma nueve uno dos cero", T, 1574.9120, F, 10);
        assertNumberPoint("veintitrés coma cero uno cero dos tres", T, 23.01023, F, 7);
        assertNumberPoint("cuatro coma cero cinco", T, 4.05, F, 4);
        assertNumberPoint("cuatro coma seis siete", T, 4.67, F, 4);
        assertNumberPoint("3645,7183", T, 3645.7183, F, 3);
        assertNumberPoint("ochenta coma 6745", T, 80.6745, F, 3);
        // Spoken < 1000 decimals after coma/punto
        assertNumberPoint("tres coma catorce", T, 3.14, F, 3);
        assertNumberPoint("cuatro coma sesenta y siete", T, 4.67, F, 5);
        assertNumberPoint("cuatro coma cero veinticinco", T, 4.025, F, 4);
        assertNumberPoint("uno coma ciento veinticinco", T, 1.125, F, 4);
        assertNumberPoint("uno punto veinte", T, 1.2, F, 3);
        assertNumberPoint("10, veinte", T, 10, F, 1);
        // Hybrid "." decimals (Q4 = A)
        assertNumberPoint("3.14", T, 3.14, F, 3);
        assertNumberPoint("0.5", T, 0.5, F, 3);
        assertNumberPoint("0.500", T, 0.5, F, 3);
        assertNumberPoint("12.5", T, 12.5, F, 3);
        assertNumberPoint("1234.56", T, 1234.56, F, 3);
        assertNumberPoint("1.000", T, 1000, F, 3);
        assertNumberPoint("3.141", T, 3141, F, 3);
        assertNumberPoint("3. 14", T, 3, F, 1);
        assertNumberPoint("67.104.23", T, 67104, F, 3);
    }

    @Test
    public void testNumberPointFraction() {
        assertNumberPoint("veintitrés millones cien mil sesenta y cuatro sobre dieciséis", F, 1443754, F, 9);
        assertNumberPoint("ocho mil ciento noventa y dos dividido por cuatro mil noventa y seis", T, 2, F, 13);
        assertNumberPoint("veinte dividido entre cien", T, 0.2, F, 4);
        assertNumberPoint("tres partido por cuatro", T, 0.75, F, 4);
        assertNumberPoint("tres partido entre cuatro", T, 0.75, F, 4);
        assertNumberPoint("diez dividido para dos", T, 5, F, 4);
        assertNumberPoint("noventa y ocho sobre cien", T, 0.98, F, 5);
        assertNumberPoint("veinticuatro sobre sesenta y cinco", T, 24.0 / 65.0, F, 5);
        assertNumberPoint("1 / 0", T, 1, F, 1);
    }

    @Test
    public void testNumberPointOrdinal() {
        assertNumberPoint("quinto coma seis", T, 5, T, 1);
        assertNumberPoint("ocho coma un segundo", F, 8, F, 1);
        assertNumberPoint("nueve sobre trigésimo noveno", T, 9, F, 1);
    }

    @Test
    public void testNumberPointNull() {
        assertNumberPointNull("", F);
        assertNumberPointNull("hola mundo", T);
        assertNumberPointNull("coma", F);
        assertNumberPointNull("coma veinte", T);
        assertNumberPointNull("coma ochocientos", T);
        assertNumberPointNull(", 5", T);
        assertNumberPointNull(",5", T);
        assertNumberPointNull(".5", T);
        assertNumberPointNull("sobre dos", F);
        assertNumberPointNull(" uno dividido por cinco", T);
    }

    @Test
    public void testNumberSignPoint() {
        assertNumberSignPoint("menos setenta y seis mil sobre 23", T, -76000.0 / 23.0, F, 7);
        assertNumberSignPoint("menos doce", T, -12, F, 2);
        assertNumberSignPoint("más un millón", T, 1000000, F, 3);
        assertNumberSignPoint("-1843", F, -1843, F, 2);
        assertNumberSignPoint("+573.976", T, 573976, F, 4);
        assertNumberSignPoint("menos 42903,5", T, -42903.5, F, 4);
        assertNumberSignPoint("-3.14", T, -3.14, F, 4);
    }

    @Test
    public void testNumberSignPointOrdinal() {
        assertNumberSignPoint("menos duodécimo", T, -12, T, 2);
        assertNumberSignPoint("-centésimo", T, -100, T, 2);
        assertNumberSignPointNull("menos primero", F);
        assertNumberSignPointNull("-centésimo", F);
    }

    @Test
    public void testNumberSignPointNull() {
        assertNumberSignPointNull("", F);
        assertNumberSignPointNull("hola como estas", T);
        assertNumberSignPointNull("menos coma cero cuatro", T);
        assertNumberSignPointNull("menos menos diez", F);
        assertNumberSignPointNull("+- 5", F);
    }

    @Test
    public void testNumberMustBeInteger() {
        assertNumberMustBeInteger("veintitrés", 23, F, 1);
        assertNumberMustBeInteger("quinto", 5, T, 1);
        assertNumberMustBeInteger("una docena", 12, F, 2);
        assertNumberMustBeInteger("docena", 12, F, 1);
        assertNumberMustBeInteger("3.14", 3, F, 1);
        assertNumberMustBeInteger("tres coma cinco", 3, F, 1);
        assertNumberMustBeInteger("tres cuartos", 3, F, 1);
        assertNumberMustBeInteger("veinte a cinco", 20, F, 1);
        assertNumberMustBeInteger("veinte - cinco", 20, F, 1);
        assertNumberMustBeInteger("treinta con cinco", 30, F, 1);
        assertNumberMustBeIntegerNull("media");
        assertNumberMustBeIntegerNull(", 5");
    }

    @Test
    public void testDivideByDenominatorIfPossible() {
        assertDivideByDenominatorIfPossible("quintos", n(5, F), n(1, F), 1);
        assertDivideByDenominatorIfPossible("tercio", n(1, F), n(1.0 / 3.0, F), 1);
        assertDivideByDenominatorIfPossible("tercios", n(2, F), n(2.0 / 3.0, F), 1);
        assertDivideByDenominatorIfPossible("doceavos", n(3, F), n(0.25, F), 1);
        assertDivideByDenominatorIfPossible("diecisieteavos", n(2, F), n(2.0 / 17.0, F), 1);
        assertDivideByDenominatorIfPossible("por ciento", n(50, F), n(0.5, F), 2);
        assertDivideByDenominatorIfPossible("por mil", n(25, F), n(0.025, F), 2);
        assertDivideByDenominatorIfPossible("docena dos", n(3, F), n(36, F), 1);
        assertDivideByDenominatorIfPossible("cuarteto", n(2, F), n(8, F), 1);
        assertDivideByDenominatorIfPossible("media y", n(19, F), n(9.5, F), 1);
        assertDivideByDenominatorIfPossible("%", n(50, F), n(0.5, F), 1);
        assertDivideByDenominatorIfPossible("‰", n(1000, F), n(1, F), 1);
        assertDivideByDenominatorIfPossible("cuarto", n(16, F), n(4, F), 1);
        assertDivideByDenominatorIfPossible("gente", n(98, F), n(98, F), 0);
    }
}
