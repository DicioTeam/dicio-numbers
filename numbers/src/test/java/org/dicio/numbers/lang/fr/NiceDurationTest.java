package org.dicio.numbers.lang.fr;

import org.dicio.numbers.formatter.Formatter;
import org.dicio.numbers.test.NiceDurationTestBase;
import org.junit.Test;

public class NiceDurationTest extends NiceDurationTestBase {
    @Override
    public Formatter buildNumberFormatter() {
        return new FrenchFormatter();
    }

    @Test
    public void minutesAndHours() {
        assertDuration("quinze minutes", true, 0, 0, 15, 0);
        assertDuration("un heure trente minutes", true, 0, 1, 30, 0);
    }
}
