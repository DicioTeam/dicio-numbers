package org.dicio.numbers.lang.fr;

import org.dicio.numbers.ParserFormatter;
import org.junit.BeforeClass;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class NiceNumberTest {

    private static ParserFormatter pf;

    @BeforeClass
    public static void setup() {
        pf = new ParserFormatter(new FrenchFormatter(), new FrenchParser());
    }

    @Test
    public void niceNumbers() {
        assertEquals("96", pf.niceNumber(96).speech(false).get());
        assertEquals("quatre-vingt-seize", pf.niceNumber(96).speech(true).get());
        assertEquals(String.format("%.2f", 3.14), pf.niceNumber(3.14).speech(false).get());
        assertEquals("trois virgule quatorze", pf.niceNumber(3.14).speech(true).get());
    }
}
