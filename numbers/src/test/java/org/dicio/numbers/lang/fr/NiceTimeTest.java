package org.dicio.numbers.lang.fr;

import org.dicio.numbers.ParserFormatter;
import org.junit.BeforeClass;
import org.junit.Test;

import java.time.LocalTime;

import static org.junit.Assert.assertEquals;

public class NiceTimeTest {

    private static ParserFormatter pf;

    @BeforeClass
    public static void setup() {
        pf = new ParserFormatter(new FrenchFormatter(), new FrenchParser());
    }

    @Test
    public void niceTimeSpeech() {
        assertEquals("midi", pf.niceTime(LocalTime.of(12, 0)).speech(true).get());
        assertEquals("minuit", pf.niceTime(LocalTime.of(0, 0)).speech(true).get());
        assertEquals("neuf heure trente", pf.niceTime(LocalTime.of(9, 30)).speech(true).get());
    }

    @Test
    public void niceTimeDisplay() {
        assertEquals("9:30", pf.niceTime(LocalTime.of(9, 30)).speech(false).get());
    }
}
