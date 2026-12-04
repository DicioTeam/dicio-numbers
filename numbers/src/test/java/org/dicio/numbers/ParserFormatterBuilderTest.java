package org.dicio.numbers;

import org.junit.Test;

import java.util.Locale;

import static org.dicio.numbers.ParserFormatterBuilder.ParserFormatterPair;
import static org.dicio.numbers.ParserFormatterBuilder.parserFormatterPairForLocale;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

public class ParserFormatterBuilderTest {

    @Test
    public void parserFormatterPairForLocaleEnglish() {
        final ParserFormatterPair pfp = parserFormatterPairForLocale(Locale.ENGLISH);
        assertNotNull(pfp);
        assertNotNull(pfp.formatter);
        assertNotNull(pfp.parser);
    }

    @Test
    public void numberParserFormatterConstructorEnglish() {
        final ParserFormatter npf = new ParserFormatter(Locale.ENGLISH);
        final ParserFormatterPair pfp = parserFormatterPairForLocale(Locale.ENGLISH);

        assertEquals(pfp.formatter.pronounceNumber(42534, 0, true, false, false),
                npf.pronounceNumber(42534).places(0).shortScale(true).scientific(false).ordinal(false).get());
        assertEquals(pfp.parser.extractNumber(pfp.parser.tokenize("first twenty four three point two"), true, false, false).invoke(),
                npf.extractNumber("hello first twenty four three point two").shortScale(true).preferOrdinal(false).integerOnly(false).parseFirst());
    }

    @Test
    public void parserFormatterPairForLocaleSpanish() {
        for (final Locale locale : new Locale[]{new Locale("es"), new Locale("es", "ES")}) {
            final ParserFormatterPair pfp = parserFormatterPairForLocale(locale);
            assertNotNull(pfp);
            assertNotNull(pfp.formatter);
            assertNotNull(pfp.parser);
        }
    }

    @Test
    public void numberParserFormatterConstructorSpanish() {
        final Locale spanish = new Locale("es");
        final ParserFormatter npf = new ParserFormatter(spanish);
        final ParserFormatterPair pfp = parserFormatterPairForLocale(spanish);

        assertEquals(pfp.formatter.pronounceNumber(42534, 0, false, false, false),
                npf.pronounceNumber(42534).places(0).shortScale(false).scientific(false).ordinal(false).get());
        assertEquals(pfp.parser.extractNumber(pfp.parser.tokenize("primero veinticuatro tres coma dos"), false, false, false).invoke(),
                npf.extractNumber("hola primero veinticuatro tres coma dos").shortScale(false).preferOrdinal(false).integerOnly(false).parseFirst());
    }

    @Test(expected = IllegalArgumentException.class)
    public void parserFormatterPairForLocaleUnsupported() {
        parserFormatterPairForLocale(Locale.ROOT);
    }

    @Test(expected = IllegalArgumentException.class)
    public void numberParserFormatterConstructorUnsupported() {
        new ParserFormatter(Locale.ROOT);
    }
}
