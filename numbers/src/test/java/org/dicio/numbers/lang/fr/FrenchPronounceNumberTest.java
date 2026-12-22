package org.dicio.numbers.lang.fr;

import org.dicio.numbers.ParserFormatter;
import org.junit.BeforeClass;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class FrenchPronounceNumberTest {

    private static ParserFormatter pf;

    @BeforeClass
    public static void setup() {
        pf = new ParserFormatter(new FrenchFormatter(), null);
    }

    @Test
    public void smallIntegers() {
        assertEquals("zéro", pf.pronounceNumber(0).get());
        assertEquals("un", pf.pronounceNumber(1).get());
        assertEquals("dix", pf.pronounceNumber(10).get());
        assertEquals("quinze", pf.pronounceNumber(15).get());
        assertEquals("vingt", pf.pronounceNumber(20).get());
        assertEquals("vingt et un", pf.pronounceNumber(21).get());
        assertEquals("soixante et onze", pf.pronounceNumber(71).get());
        assertEquals("quatre-vingts", pf.pronounceNumber(80).get());
        assertEquals("quatre-vingt-un", pf.pronounceNumber(81).get());
        assertEquals("quatre-vingt-dix", pf.pronounceNumber(90).get());
    }

    @Test
    public void hundredsAndThousands() {
        assertEquals("cent", pf.pronounceNumber(100).get());
        assertEquals("deux cents", pf.pronounceNumber(200).get());
        assertEquals("deux cent un", pf.pronounceNumber(201).get());
        assertEquals("six cent soixante-dix-huit", pf.pronounceNumber(678).get());
        assertEquals("mille", pf.pronounceNumber(1000).get());
        assertEquals("deux mille", pf.pronounceNumber(2000).get());
        assertEquals("un million", pf.pronounceNumber(1000000).get());
    }

    @Test
    public void negativeNumbers() {
        assertEquals("moins un", pf.pronounceNumber(-1).get());
        assertEquals("moins vingt et un", pf.pronounceNumber(-21).get());
    }

    @Test
    public void edgeCases() {
        assertEquals("infini", pf.pronounceNumber(Double.POSITIVE_INFINITY).get());
        assertEquals("moins infini", pf.pronounceNumber(Double.NEGATIVE_INFINITY).get());
        assertEquals("pas un nombre", pf.pronounceNumber(Double.NaN).get());
    }
}
