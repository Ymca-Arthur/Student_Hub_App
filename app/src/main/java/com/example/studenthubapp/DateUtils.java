package com.example.studenthubapp;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/**
 * Small helpers for dates. Dates are saved as text "yyyy-MM-dd", because text in that format
 * sorts in the right order (orderBy("date") in Firestore works) and is easy to read in the console.
 */
public class DateUtils {

    public static final String PATTERN = "yyyy-MM-dd";

    /** Today's date as "yyyy-MM-dd". */
    public static String today() {
        return format(Calendar.getInstance());
    }

    /** A Calendar as "yyyy-MM-dd". */
    public static String format(Calendar calendar) {
        return new SimpleDateFormat(PATTERN, Locale.US).format(calendar.getTime());
    }

    /** "yyyy-MM-dd" to a Calendar at midnight, or null if the text is not a date. */
    public static Calendar parse(String date) {
        if (date == null) {
            return null;
        }
        SimpleDateFormat format = new SimpleDateFormat(PATTERN, Locale.US);
        format.setLenient(false); // refuse dates like 2027-02-31
        try {
            Date parsed = format.parse(date);
            Calendar calendar = Calendar.getInstance();
            calendar.setTime(parsed);
            return calendar;
        } catch (ParseException e) {
            return null;
        }
    }

    /**
     * How many days from today until the date: 0 = today, 1 = tomorrow, -1 = yesterday.
     * Returns Integer.MAX_VALUE when the text is not a date, so broken data sorts last.
     */
    public static int daysUntil(String date) {
        Calendar target = parse(date);
        if (target == null) {
            return Integer.MAX_VALUE;
        }
        Calendar today = parse(today());
        long millis = target.getTimeInMillis() - today.getTimeInMillis();
        // Math.round, not division alone: a day is 23 or 25 hours when the clocks change.
        return (int) Math.round(millis / (24.0 * 60 * 60 * 1000));
    }

    /** Adds days to a "yyyy-MM-dd" date. Negative days go back. */
    public static String addDays(String date, int days) {
        Calendar calendar = parse(date);
        if (calendar == null) {
            return date;
        }
        calendar.add(Calendar.DAY_OF_MONTH, days);
        return format(calendar);
    }

    /** Day of the week for a date: 1 = Sunday ... 7 = Saturday (same as Calendar.SUNDAY...). */
    public static int dayOfWeek(String date) {
        Calendar calendar = parse(date);
        return calendar == null ? 0 : calendar.get(Calendar.DAY_OF_WEEK);
    }
}
