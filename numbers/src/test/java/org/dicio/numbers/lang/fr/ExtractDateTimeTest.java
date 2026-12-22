package org.dicio.numbers.lang.fr;

import org.dicio.numbers.test.WithTokenizerTestBase;
import org.junit.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class ExtractDateTimeTest extends WithTokenizerTestBase {

    // Tuesday the 10th of May, 2022, 19:38:36
    private static final LocalDateTime NOW = LocalDateTime.of(2022, 5, 10, 19, 38, 36);

    @Override
    public String configFolder() {
        return "config/fr-fr";
    }

    private <T> T extractDateTime(final String utterance,
                                   final java.util.function.Function<FrenchDateTimeExtractor, T> function) {
        return function.apply(new FrenchDateTimeExtractor(
                new org.dicio.numbers.parser.lexer.TokenStream(tokenizer.tokenize(utterance)), NOW
        ));
    }

    @Test
    public void hours() {
        assertEquals(15, (int) extractDateTime("à quinze heures", FrenchDateTimeExtractor::hour));
        assertEquals(15, (int) extractDateTime("à 15h30", FrenchDateTimeExtractor::hour));
        assertEquals(8, (int) extractDateTime("à huit heures", FrenchDateTimeExtractor::hour));
        assertEquals(12, (int) extractDateTime("midi", FrenchDateTimeExtractor::noonMidnightLike));
        assertEquals(0, (int) extractDateTime("minuit", FrenchDateTimeExtractor::noonMidnightLike));
        assertEquals(LocalTime.of(15, 30),
                extractDateTime("à trois heures et demie l'après midi", FrenchDateTimeExtractor::timeWithAmpm));
        assertEquals(LocalTime.of(19, 0),
                extractDateTime("ce soir", FrenchDateTimeExtractor::timeWithAmpm));
        assertEquals(LocalTime.of(8, 15),
                extractDateTime("à huit heures et quart du matin", FrenchDateTimeExtractor::timeWithAmpm));
    }

    @Test
    public void dates() {
        assertEquals(LocalDate.of(2022, 5, 14),
                extractDateTime("samedi 14 mai", FrenchDateTimeExtractor::date));
        assertEquals(LocalDate.of(2022, 5, 1),
                extractDateTime("premier mai", FrenchDateTimeExtractor::date));
        assertEquals(LocalDate.of(2021, 7, 14),
                extractDateTime("14 juillet 2021", FrenchDateTimeExtractor::date));
    }

    @Test
    public void relativeDays() {
        assertEquals(-1, (int) extractDateTime("hier", FrenchDateTimeExtractor::relativeYesterday));
        assertEquals(-2, (int) extractDateTime("avant hier", FrenchDateTimeExtractor::relativeYesterday));
        assertEquals(1, (int) extractDateTime("demain", FrenchDateTimeExtractor::relativeTomorrow));
        assertEquals(2, (int) extractDateTime("après demain", FrenchDateTimeExtractor::relativeTomorrow));
        assertEquals(LocalDate.of(2022, 5, 11),
                NOW.toLocalDate().plusDays(extractDateTime("demain", FrenchDateTimeExtractor::relativeTomorrow)));
    }

    @Test
    public void dateTimes() {
        assertEquals(LocalDateTime.of(2022, 5, 14, 15, 30),
                extractDateTime("samedi 14 mai à quinze heures trente", FrenchDateTimeExtractor::dateTime));
        assertEquals(LocalDateTime.of(2022, 5, 11, 9, 0),
                extractDateTime("demain à neuf heures", FrenchDateTimeExtractor::dateTime));
        assertEquals(LocalDateTime.of(2022, 5, 10, 19, 38, 36).toLocalDate().atTime(12, 0),
                extractDateTime("midi", FrenchDateTimeExtractor::dateTime));
        assertNull(extractDateTime("bonjour comment ça va", FrenchDateTimeExtractor::dateTime));
    }
}
