package com.example.studenthubapp;

import org.junit.Test;

import java.util.Calendar;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Tests for ScheduleUtils: "HH:mm" text, minutes and day tabs. */
public class ScheduleUtilsTest {

    @Test
    public void toMinutes_validTimes() {
        assertEquals(510, ScheduleUtils.toMinutes("08:30"));
        assertEquals(0, ScheduleUtils.toMinutes("00:00"));
        assertEquals(23 * 60 + 59, ScheduleUtils.toMinutes("23:59"));
    }

    @Test
    public void toMinutes_brokenTimesGiveMinusOne() {
        assertEquals(-1, ScheduleUtils.toMinutes(null));
        assertEquals(-1, ScheduleUtils.toMinutes("abc"));
        assertEquals(-1, ScheduleUtils.toMinutes("25:00"));
        assertEquals(-1, ScheduleUtils.toMinutes("8:75"));
    }

    @Test
    public void formatTime_padsWithZeros() {
        assertEquals("08:05", ScheduleUtils.formatTime(8, 5));
    }

    @Test
    public void isNow_startIncludedEndExcluded() {
        assertTrue(ScheduleUtils.isNow("08:00", "08:45", "08:00"));
        assertTrue(ScheduleUtils.isNow("08:00", "08:45", "08:44"));
        assertFalse(ScheduleUtils.isNow("08:00", "08:45", "08:45"));
        assertFalse(ScheduleUtils.isNow("08:00", "oops", "08:10"));
    }

    @Test
    public void durationMinutes() {
        assertEquals(45, ScheduleUtils.durationMinutes("08:00", "08:45"));
        assertEquals(0, ScheduleUtils.durationMinutes("09:00", "08:45")); // end before start
    }

    @Test
    public void tabs_sundayToFriday_saturdayOpensSunday() {
        assertEquals(0, ScheduleUtils.todayTab(Calendar.SUNDAY));
        assertEquals(5, ScheduleUtils.todayTab(Calendar.FRIDAY));
        assertEquals(0, ScheduleUtils.todayTab(Calendar.SATURDAY));
        assertEquals(Calendar.FRIDAY, ScheduleUtils.tabToDay(5));
    }
}
