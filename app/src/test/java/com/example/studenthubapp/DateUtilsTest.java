package com.example.studenthubapp;

import org.junit.Test;

import java.util.Calendar;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

/** Tests for DateUtils. Plain JUnit: runs on the computer, no phone needed. */
public class DateUtilsTest {

    @Test
    public void parse_acceptsRealDates() {
        assertNotNull(DateUtils.parse("2026-12-16"));
        assertNotNull(DateUtils.parse("2028-02-29")); // a leap year
    }

    @Test
    public void parse_refusesBrokenText() {
        assertNull(DateUtils.parse(null));
        assertNull(DateUtils.parse("hello"));
        assertNull(DateUtils.parse("2027-02-31")); // February has no 31st
    }

    @Test
    public void addDays_crossesMonthsAndYears() {
        assertEquals("2027-01-01", DateUtils.addDays("2026-12-31", 1));
        assertEquals("2026-02-28", DateUtils.addDays("2026-03-01", -1));
        assertEquals("2028-02-29", DateUtils.addDays("2028-02-28", 1));
    }

    @Test
    public void addDays_leavesBrokenTextAsItIs() {
        assertEquals("oops", DateUtils.addDays("oops", 3));
    }

    @Test
    public void dayOfWeek_usesCalendarNumbers() {
        assertEquals(Calendar.WEDNESDAY, DateUtils.dayOfWeek("2026-12-16"));
        assertEquals(Calendar.SATURDAY, DateUtils.dayOfWeek("2026-12-19"));
        assertEquals(0, DateUtils.dayOfWeek("not a date"));
    }

    @Test
    public void daysUntil_countsFromToday() {
        String today = DateUtils.today();
        assertEquals(0, DateUtils.daysUntil(today));
        assertEquals(1, DateUtils.daysUntil(DateUtils.addDays(today, 1)));
        assertEquals(-3, DateUtils.daysUntil(DateUtils.addDays(today, -3)));
        // Over 200 days the clocks change at least once; Math.round keeps the count right.
        assertEquals(200, DateUtils.daysUntil(DateUtils.addDays(today, 200)));
    }

    @Test
    public void daysUntil_brokenDateSortsLast() {
        assertEquals(Integer.MAX_VALUE, DateUtils.daysUntil("nope"));
    }
}
