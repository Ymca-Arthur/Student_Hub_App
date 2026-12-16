package com.example.studenthubapp;

import org.junit.Test;

import java.util.Locale;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Tests for GradeCalculator: the weighted average and the "what do I need?" formula. */
public class GradeCalculatorTest {

    private static final double DELTA = 0.0001; // doubles are compared "close enough"

    @Test
    public void empty_averageIsZero() {
        GradeCalculator calculator = new GradeCalculator();
        assertTrue(calculator.isEmpty());
        assertEquals(0, calculator.getAverage(), DELTA);
    }

    @Test
    public void weightedAverage_exampleFromTheComment() {
        GradeCalculator calculator = new GradeCalculator();
        calculator.add(90, 5); // Math, 5 units
        calculator.add(80, 3); // English, 3 units
        assertEquals(86.25, calculator.getAverage(), DELTA);
        assertEquals(8, calculator.getTotalWeight(), DELTA);
        assertFalse(calculator.isEmpty());
    }

    @Test
    public void zeroWeight_isIgnored() {
        GradeCalculator calculator = new GradeCalculator();
        calculator.add(100, 0);
        assertTrue(calculator.isEmpty());
    }

    @Test
    public void scoreNeeded_simpleCase() {
        // Average 80 over weight 1; to reach 85 with one more grade of weight 1 you need 90.
        assertEquals(90, GradeCalculator.scoreNeeded(80, 1, 85, 1), DELTA);
    }

    @Test
    public void scoreNeeded_canBeAbove100() {
        assertTrue(GradeCalculator.scoreNeeded(60, 9, 90, 1) > 100);
    }

    @Test(expected = IllegalArgumentException.class)
    public void scoreNeeded_zeroWeightIsRefused() {
        GradeCalculator.scoreNeeded(80, 1, 85, 0);
    }

    @Test
    public void formatting() {
        Locale before = Locale.getDefault();
        Locale.setDefault(Locale.US); // the format uses the phone's language
        try {
            assertEquals("87.4", GradeCalculator.oneDecimal(87.44));
            assertEquals("5", GradeCalculator.formatNumber(5.0));
            assertEquals("2.5", GradeCalculator.formatNumber(2.5));
        } finally {
            Locale.setDefault(before); // put it back, so other tests are not affected
        }
    }
}
