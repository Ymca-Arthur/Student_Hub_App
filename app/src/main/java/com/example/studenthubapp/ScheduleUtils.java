package com.example.studenthubapp;

import java.util.Calendar;
import java.util.Locale;

/**
 * Small helpers for lesson times. Times are saved as text "HH:mm" (for example "08:30").
 *
 * This class uses plain Java only (no Android, no Firebase), so it can be tested on a computer
 * without a phone, and it is easy to explain: every method takes text or numbers and returns text or numbers.
 */
public class ScheduleUtils {

    /** The first and last school days, with the same numbers as java.util.Calendar (1 = Sunday). */
    public static final int FIRST_DAY = Calendar.SUNDAY; // 1
    public static final int LAST_DAY = Calendar.FRIDAY;  // 6 (no Saturday: Shabbat)

    /**
     * "08:30" to minutes since midnight: 8 * 60 + 30 = 510.
     * Working in minutes makes comparing and subtracting times simple integer math.
     * Returns -1 when the text is not a real time (null, "abc", "25:00", "8:75"...).
     */
    public static int toMinutes(String hhmm) {
        if (hhmm == null) {
            return -1;
        }
        String[] parts = hhmm.trim().split(":");
        if (parts.length != 2) {
            return -1;
        }
        try {
            int hour = Integer.parseInt(parts[0]);
            int minute = Integer.parseInt(parts[1]);
            if (hour < 0 || hour > 23 || minute < 0 || minute > 59) {
                return -1;
            }
            return hour * 60 + minute;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /**
     * 8, 5 to "08:05". The %02d means "at least 2 digits, fill with 0", so the text always
     * has the same length and sorts correctly. Locale.US keeps the digits Western (0-9) on every phone.
     */
    public static String formatTime(int hour, int minute) {
        return String.format(Locale.US, "%02d:%02d", hour, minute);
    }

    /**
     * True when "now" is inside the lesson: start <= now < end.
     * At 08:45 exactly, the 08:00-08:45 lesson is over and the next one has started.
     */
    public static boolean isNow(String start, String end, String nowHHmm) {
        int startMinutes = toMinutes(start);
        int endMinutes = toMinutes(end);
        int nowMinutes = toMinutes(nowHHmm);
        if (startMinutes < 0 || endMinutes < 0 || nowMinutes < 0) {
            return false; // a broken time is never "now"
        }
        return startMinutes <= nowMinutes && nowMinutes < endMinutes;
    }

    /** How long a lesson is in minutes, or 0 if a time is broken or the end is not after the start. */
    public static int durationMinutes(String start, String end) {
        int startMinutes = toMinutes(start);
        int endMinutes = toMinutes(end);
        if (startMinutes < 0 || endMinutes <= startMinutes) {
            return 0;
        }
        return endMinutes - startMinutes;
    }

    /**
     * Which tab to open for a Calendar day: Sunday (1) is tab 0 ... Friday (6) is tab 5.
     * Saturday (7) has no tab, so it opens Sunday: the next school day.
     */
    public static int todayTab(int calendarDayOfWeek) {
        if (calendarDayOfWeek >= FIRST_DAY && calendarDayOfWeek <= LAST_DAY) {
            return calendarDayOfWeek - 1;
        }
        return 0;
    }

    /** The other way round: tab 0 is Sunday (1) ... tab 5 is Friday (6). */
    public static int tabToDay(int tabIndex) {
        return tabIndex + 1;
    }

    /** The current time on the phone as "HH:mm". */
    public static String nowHHmm() {
        Calendar now = Calendar.getInstance();
        return formatTime(now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE));
    }
}
