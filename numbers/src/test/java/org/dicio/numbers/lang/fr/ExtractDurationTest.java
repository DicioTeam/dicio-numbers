package org.dicio.numbers.lang.fr;

import org.dicio.numbers.ParserFormatter;
import org.dicio.numbers.test.WithTokenizerTestBase;
import org.dicio.numbers.unit.Duration;
import org.dicio.numbers.util.DurationExtractorUtils;
import org.junit.Test;

import java.time.temporal.ChronoUnit;

import static org.dicio.numbers.test.TestUtils.T;
import static org.dicio.numbers.test.TestUtils.t;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class ExtractDurationTest extends WithTokenizerTestBase {

    @Override
    public String configFolder() {
        return "config/fr-fr";
    }

    private void assertJavaDuration(final String utterance, final java.time.Duration expected) {
        final org.dicio.numbers.parser.lexer.TokenStream ts =
                new org.dicio.numbers.parser.lexer.TokenStream(tokenizer.tokenize(utterance));
        final Duration actual = new DurationExtractorUtils(
                ts, new FrenchNumberExtractor(ts)::numberNoOrdinal
        ).duration();
        assertEquals("wrong duration for \"" + utterance + "\"",
                expected, actual == null ? null : actual.toJavaDuration());
    }

    @Test
    public void minutesAndHours() {
        assertJavaDuration("une minute", t(60));
        assertJavaDuration("deux minutes", t(120));
        assertJavaDuration("une heure", t(3600));
        assertJavaDuration("deux heures", t(7200));
        assertJavaDuration("quinze minutes", t(900));
        assertJavaDuration("quatre vingt seize secondes", t(96));
        assertJavaDuration("septante deux minutes", t(72 * 60));
        assertJavaDuration("nonante neuf secondes", t(99));
    }

    @Test
    public void quartersAndHalves() {
        assertJavaDuration("un quart d'heure", t(900));
        assertJavaDuration("un quart d heure", t(900));
        assertJavaDuration("deux quarts d'heure", t(1800));
        assertJavaDuration("une demi heure", t(1800));
        assertJavaDuration("une heure et demie", t(5400));
        assertJavaDuration("une heure et quart", t(4500));
        assertJavaDuration("deux heures et demie", t(9000));
    }

    @Test
    public void compoundDurations() {
        assertJavaDuration("deux minutes et trente secondes", t(150));
        assertJavaDuration("une heure, vingt minutes et dix secondes", t(4810));
        assertJavaDuration("cinq minutes", t(300));
        assertJavaDuration("trois jours", new org.dicio.numbers.unit.Duration().plus(3, ChronoUnit.DAYS).toJavaDuration());
        assertJavaDuration("une semaine", new org.dicio.numbers.unit.Duration().plus(1, ChronoUnit.WEEKS).toJavaDuration());
        assertJavaDuration("deux ans", new org.dicio.numbers.unit.Duration().plus(2, ChronoUnit.YEARS).toJavaDuration());
    }

    @Test
    public void abbreviationsAndDecimals() {
        assertJavaDuration("30s", t(30));
        assertJavaDuration("5 min", t(300));
        assertJavaDuration("2 h", t(7200));
        assertJavaDuration("une virgule cinq secondes", java.time.Duration.ofMillis(1500));
    }

    @Test
    public void roundTripFormatter() {
        final ParserFormatter pf = new ParserFormatter(new FrenchFormatter(), new FrenchParser());
        final java.time.Duration[] alternatives = {
                t(1), t(5 * 60), t(2 * 3600), t(45)
        };
        for (int i = 0; i < (1 << alternatives.length); ++i) {
            java.time.Duration durationToTest = java.time.Duration.ZERO;
            for (int j = 0; j < alternatives.length; ++j) {
                if ((i & (1 << j)) != 0) {
                    durationToTest = durationToTest.plus(alternatives[j]);
                }
            }
            final String formatted = pf.niceDuration(new Duration(durationToTest)).speech(T).get();
            final org.dicio.numbers.parser.lexer.TokenStream ts =
                    new org.dicio.numbers.parser.lexer.TokenStream(tokenizer.tokenize(formatted));
            final Duration actual = new DurationExtractorUtils(
                    ts, new FrenchNumberExtractor(ts)::numberNoOrdinal
            ).duration();
            assertEquals("round trip failed for \"" + formatted + "\"",
                    durationToTest, actual == null ? null : actual.toJavaDuration());
        }
    }
}
