package org.dicio.numbers.lang.fr;

import org.dicio.numbers.formatter.Formatter;
import org.dicio.numbers.test.DateTimeTestBase;

public class DateTimeTest extends DateTimeTestBase {
    @Override
    public String configFolder() {
        return "config/fr-fr";
    }

    @Override
    public Formatter buildNumberFormatter() {
        return new FrenchFormatter();
    }
}
