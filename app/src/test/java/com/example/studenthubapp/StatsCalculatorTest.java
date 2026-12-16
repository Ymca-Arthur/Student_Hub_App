package com.example.studenthubapp;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

/** Tests for StatsCalculator, with today fixed to 2026-12-16. */
public class StatsCalculatorTest {

    private static final String TODAY = "2026-12-16";

    private static List<StatsCalculator.Entry> sampleEntries() {
        return Arrays.asList(
                new StatsCalculator.Entry("Math", "2026-12-16", 25),
                new StatsCalculator.Entry("English", "2026-12-15", 50),
                new StatsCalculator.Entry("Math", "2026-12-14", 25),
                new StatsCalculator.Entry("Biology", "2026-12-01", 75));
    }

    @Test
    public void minutesPerSubject_biggestFirst_tiesByName() {
        Map<String, Integer> perSubject = StatsCalculator.minutesPerSubject(sampleEntries());
        assertEquals(Arrays.asList("Biology", "English", "Math"), new ArrayList<>(perSubject.keySet()));
        assertEquals(Integer.valueOf(75), perSubject.get("Biology"));
        assertEquals(Integer.valueOf(50), perSubject.get("Math"));
    }

    @Test
    public void totalMinutes() {
        assertEquals(175, StatsCalculator.totalMinutes(sampleEntries()));
    }

    @Test
    public void streak_countsBackFromToday() {
        Set<String> days = new HashSet<>(Arrays.asList("2026-12-14", "2026-12-15", "2026-12-16"));
        assertEquals(3, StatsCalculator.streakDays(days, TODAY));
    }

    @Test
    public void streak_nothingYetToday_isNotBroken() {
        Set<String> days = new HashSet<>(Arrays.asList("2026-12-14", "2026-12-15"));
        assertEquals(2, StatsCalculator.streakDays(days, TODAY));
    }

    @Test
    public void streak_gapBreaksIt() {
        Set<String> days = new HashSet<>(Arrays.asList("2026-12-13"));
        assertEquals(0, StatsCalculator.streakDays(days, TODAY));
    }

    @Test
    public void minutesPerDay_oldestFirst_ignoresOlderEntries() {
        int[] expected = {0, 0, 0, 0, 25, 50, 25}; // 10/12 ... 16/12
        assertArrayEquals(expected, StatsCalculator.minutesPerDay(sampleEntries(), TODAY, 7));
    }
}
