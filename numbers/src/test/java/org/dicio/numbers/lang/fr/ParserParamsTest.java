package org.dicio.numbers.lang.fr;

import org.dicio.numbers.parser.Parser;
import org.dicio.numbers.parser.param.ParserParamsTestBase;
import org.dicio.numbers.test.TestUtils;
import org.junit.Test;

import java.time.LocalDateTime;

import static org.dicio.numbers.test.TestUtils.F;
import static org.dicio.numbers.test.TestUtils.MINUTE;
import static org.dicio.numbers.test.TestUtils.T;
import static org.dicio.numbers.test.TestUtils.n;
import static org.dicio.numbers.test.TestUtils.t;

public class ParserParamsTest extends ParserParamsTestBase {

    @Override
    protected Parser numberParser() {
        return new FrenchParser();
    }

    @Test
    public void testNumberFirst() {
        // "un"/"une" are genuine numbers in French (unlike English "a"/"an"), so they are
        // returned first by parseFirst when present.
        assertNumberFirst("mets une alarme dans quatre vingt seize minutes", F, F, F, n(1));
        assertNumberFirst("alarme dans quatre vingt seize minutes", F, F, F, n(96));
        assertNumberFirst("septante deux", T, T, T, n(72));
        assertNumberFirst("nonante neuf", T, T, T, n(99));
        assertNumberFirst("deux mille vingt six", T, F, T, n(2026));
    }

    @Test
    public void testNumberMixedWithText() {
        assertNumberMixedWithText("alarme dans quatre vingt seize minutes", F, F, F,
                "alarme dans ", n(96), " minutes");
        assertNumberMixedWithText("règle un minuteur de un quart d'heure", F, F, F,
                "règle ", n(1), " minuteur de ", n(0.25), " d'heure");
    }

    @Test
    public void testDurationFirst() {
        assertDurationFirst("mets un minuteur de un quart d'heure", T, t(15 * MINUTE));
        assertDurationFirst("mets une alarme dans quatre vingt seize minutes", T, t(96 * MINUTE));
        assertDurationFirst("dans une heure et demie", T, t(90 * MINUTE));
        assertDurationFirst("dans cinq minutes", T, t(5 * MINUTE));
        assertDurationFirst("regle un minuteur de un quart d heure", T, t(15 * MINUTE));
        assertDurationFirst("mets une alarme dans une heure et demie", T, t(90 * MINUTE));
    }

    @Test
    public void testDurationMixedWithText() {
        assertDurationMixedWithText("mets un minuteur de deux minutes et trente secondes s'il te plaît",
                T, "mets un minuteur de ", t(150), " s'il te plaît");
    }

    @Test
    public void testDateTimeFirst() {
        assertDateTimeFirst("rappelle moi demain à neuf heures",
                LocalDateTime.of(1, 2, 3, 4, 5, 6),
                LocalDateTime.of(1, 2, 4, 9, 0, 0));
    }
}
