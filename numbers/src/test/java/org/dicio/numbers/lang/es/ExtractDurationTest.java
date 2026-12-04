package org.dicio.numbers.lang.es;

import static org.dicio.numbers.test.TestUtils.DAY;
import static org.dicio.numbers.test.TestUtils.MINUTE;
import static org.dicio.numbers.test.TestUtils.t;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.dicio.numbers.ParserFormatter;
import org.dicio.numbers.test.WithTokenizerTestBase;
import org.junit.Test;

public class ExtractDurationTest extends WithTokenizerTestBase {
    @Override
    public String configFolder() {
        return "config/es-es";
    }

    @Test
    public void testNumberParserExtractDuration() {
        final ParserFormatter npf = new ParserFormatter(null, new SpanishParser());
        assertNull(npf.extractDuration("hola cómo estás").parseFirst());
        assertNull(npf.extractDuration("mil millones de euros").shortScale(true).parseFirst());
        assertNull(npf.extractDuration("un millón").shortScale(false).parseFirst());
        assertNull(npf.extractDuration("2 a las 3").parseFirst());
        assertEquals(t(DAY), npf.extractDuration("veinticuatro horas no son dos días").parseFirst().toJavaDuration());
        assertEquals(t(2 * DAY), npf.extractDuration("dos días no son veinticuatro horas").parseFirst().toJavaDuration());
        assertEquals(t(2 * MINUTE + 3), npf.extractDuration("pon un temporizador de dos minutos y tres segundos").parseFirst().toJavaDuration());
    }
}
