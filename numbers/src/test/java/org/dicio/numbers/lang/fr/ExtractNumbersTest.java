package org.dicio.numbers.lang.fr;

import org.dicio.numbers.ParserFormatter;
import org.junit.BeforeClass;
import org.junit.Test;

import static org.dicio.numbers.test.TestUtils.F;
import static org.dicio.numbers.test.TestUtils.T;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class ExtractNumbersTest {

    private static ParserFormatter pf;

    @BeforeClass
    public static void setup() {
        pf = new ParserFormatter(new FrenchFormatter(), new FrenchParser());
    }

    private void assertInteger(final String utterance, final long expected) {
        assertEquals("wrong integer for \"" + utterance + "\"",
                expected, (long) pf.extractNumber(utterance).integerOnly(T).parseFirstIfInteger());
    }

    private void assertNoNumber(final String utterance) {
        assertNull("unexpected number for \"" + utterance + "\"",
                pf.extractNumber(utterance).parseFirst());
    }

    @Test
    public void smallIntegers() {
        assertInteger("zéro", 0);
        assertInteger("un", 1);
        assertInteger("une", 1);
        assertInteger("dix", 10);
        assertInteger("onze", 11);
        assertInteger("seize", 16);
        assertInteger("dix sept", 17);
        assertInteger("dix-huit", 18);
        assertInteger("dix neuf", 19);
    }

    @Test
    public void vigesimalStandard() {
        assertInteger("vingt", 20);
        assertInteger("vingt et un", 21);
        assertInteger("vingt un", 21);
        assertInteger("vingt-deux", 22);
        assertInteger("vingt deux", 22);
        assertInteger("trente et un", 31);
        assertInteger("quarante cinq", 45);
        assertInteger("cinquante six", 56);
        assertInteger("soixante et onze", 71);
        assertInteger("soixante dix", 70);
        assertInteger("soixante douze", 72);
        assertInteger("soixante dix sept", 77);
        assertInteger("soixante-dix-huit", 78);
        assertInteger("soixante dix neuf", 79);
        assertInteger("quatre vingt", 80);
        assertInteger("quatre-vingts", 80);
        assertInteger("quatre vingt un", 81);
        assertInteger("quatre vingt seize", 96);
        assertInteger("quatre-vingt-seize", 96);
        assertInteger("quatre vingt dix", 90);
        assertInteger("quatre vingt onze", 91);
        assertInteger("quatre vingt dix neuf", 99);
    }

    @Test
    public void regionalVariants() {
        assertInteger("septante", 70);
        assertInteger("septante un", 71);
        assertInteger("septante et un", 71);
        assertInteger("huitante", 80);
        assertInteger("octante", 80);
        assertInteger("huitante deux", 82);
        assertInteger("octante trois", 83);
        assertInteger("nonante", 90);
        assertInteger("nonante neuf", 99);
        assertInteger("nonante et un", 91);
    }

    @Test
    public void hundredsThousandsAndRaw() {
        assertInteger("cent", 100);
        assertInteger("cent un", 101);
        assertInteger("deux cents", 200);
        assertInteger("deux cent un", 201);
        assertInteger("neuf cent quatre vingt dix neuf", 999);
        assertInteger("mille", 1000);
        assertInteger("mille neuf cent quatre vingt dix", 1990);
        assertInteger("deux mille vingt six", 2026);
        assertInteger("un million", 1000000);
        assertInteger("trois milliards", 3000000000L);
        assertInteger("123", 123);
        assertInteger("1.234.567", 1234567);
    }

    private double value(final org.dicio.numbers.unit.Number number) {
        return number.isInteger() ? number.integerValue() : number.decimalValue();
    }

    @Test
    public void signsDecimalsAndFractions() {
        assertEquals(-21.0, value(pf.extractNumber("moins vingt et un").parseFirst()), 0.0001);
        assertEquals(3.14, value(pf.extractNumber("trois virgule quatorze").parseFirst()), 0.0001);
        assertEquals(3.14, value(pf.extractNumber("3,14").parseFirst()), 0.0001);
        assertEquals(0.25, value(pf.extractNumber("un quart").parseFirst()), 0.0001);
        assertEquals(0.5, value(pf.extractNumber("une moitié").parseFirst()), 0.0001);
        assertEquals(0.75, value(pf.extractNumber("trois quarts").parseFirst()), 0.0001);
        assertEquals(3.0, value(pf.extractNumber("quinze sur cinq").parseFirst()), 0.0001);
    }

    @Test
    public void ordinals() {
        assertEquals(1.0, value(pf.extractNumber("premier").preferOrdinal(T).parseFirst()), 0.0001);
        assertEquals(21.0, value(pf.extractNumber("vingt et unième").preferOrdinal(T).parseFirst()), 0.0001);
        assertEquals(96.0, value(pf.extractNumber("quatre vingt seizième").preferOrdinal(T).parseFirst()), 0.0001);
        assertEquals(1.0, value(pf.extractNumber("premier").preferOrdinal(F).parseFirst()), 0.0001);
    }

    @Test
    public void noFalsePositives() {
        assertNoNumber("bonjour comment ça va");
        assertNoNumber("demain matin");
    }

    /** Real Vosk FR output is lowercase, drops accents and usually drops hyphens. */
    @Test
    public void voskStylePhrases() {
        assertInteger("calcule quatre vingt seize plus neuf", 96);
        assertInteger("calcule septante deux moins nonante neuf", 72);
        assertInteger("combien font huitante trois fois deux", 83);
        assertInteger("quatre vingt dix sept", 97);
        assertInteger("deux mille vingt six", 2026);
        assertEquals(3.14, value(pf.extractNumber("calcule trois virgule quatorze").parseFirst()), 0.0001);
    }
}
