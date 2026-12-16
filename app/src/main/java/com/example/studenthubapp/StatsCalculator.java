package com.example.studenthubapp;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The maths of the statistics screen, kept apart from the screen on purpose.
 *
 * It is plain Java: no Android and no Firebase classes. So it can be tested with a normal
 * JUnit test on the computer, without a phone, and it is easy to explain line by line.
 * (DateUtils is plain Java too: it only uses java.text and java.util.)
 */
public class StatsCalculator {

    /**
     * One study block, reduced to the three things the maths needs.
     * The screen turns each StudySession into an Entry. Fields are public and final because this
     * is only a small bundle of values that never changes after it is made.
     */
    public static class Entry {
        public final String subject;
        public final String date; // yyyy-MM-dd
        public final int minutes;

        public Entry(String subject, String date, int minutes) {
            this.subject = subject;
            this.date = date;
            this.minutes = minutes;
        }
    }

    /**
     * Minutes studied per subject, with the MOST studied subject first.
     * Returns a LinkedHashMap: a map that remembers the order the keys were put in,
     * so the caller can loop over it and get the subjects already sorted.
     * Two subjects with the same minutes are sorted by name (A to Z).
     */
    public static Map<String, Integer> minutesPerSubject(List<Entry> entries) {
        // Step 1: add up the minutes of each subject. Order does not matter yet, so a HashMap is fine.
        Map<String, Integer> totals = new HashMap<>();
        for (Entry entry : entries) {
            String subject = entry.subject == null ? "" : entry.subject;
            Integer soFar = totals.get(subject);
            totals.put(subject, (soFar == null ? 0 : soFar) + entry.minutes);
        }

        // Step 2: sort the (subject, minutes) pairs: more minutes first, then by name.
        List<Map.Entry<String, Integer>> pairs = new ArrayList<>(totals.entrySet());
        pairs.sort((a, b) -> {
            int byMinutes = Integer.compare(b.getValue(), a.getValue()); // b before a = big first
            if (byMinutes != 0) {
                return byMinutes;
            }
            return a.getKey().compareTo(b.getKey());
        });

        // Step 3: copy them into a map that keeps this order.
        Map<String, Integer> sorted = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> pair : pairs) {
            sorted.put(pair.getKey(), pair.getValue());
        }
        return sorted;
    }

    /** All the minutes added together. */
    public static int totalMinutes(List<Entry> entries) {
        int total = 0;
        for (Entry entry : entries) {
            total += entry.minutes;
        }
        return total;
    }

    /**
     * How many days in a row the student studied, ending today.
     * If there is nothing today yet, we count the run that ended yesterday: the day is not over,
     * so the streak is not broken yet. Example: studied Mon, Tue, Wed; today is Thu with nothing
     * yet: the streak is still 3.
     */
    public static int streakDays(Set<String> datesWithStudy, String today) {
        if (DateUtils.parse(today) == null) {
            return 0; // not a date: addDays would return the same text and the loop would never end
        }
        String day = today;
        if (!datesWithStudy.contains(today)) {
            day = DateUtils.addDays(today, -1);
        }
        int streak = 0;
        while (datesWithStudy.contains(day)) {
            streak++;
            day = DateUtils.addDays(day, -1); // step one day back
        }
        return streak;
    }

    /**
     * Minutes per day for the last {@code days} days, for the bar chart.
     * Index 0 is the oldest day (days-1 days ago), the last index is today.
     * Entries outside that range are ignored.
     */
    public static int[] minutesPerDay(List<Entry> entries, String today, int days) {
        int[] result = new int[days];

        // Which index belongs to which date, e.g. "2026-12-16" -> 6 when days is 7.
        Map<String, Integer> indexOfDate = new HashMap<>();
        for (int i = 0; i < days; i++) {
            indexOfDate.put(DateUtils.addDays(today, i - (days - 1)), i);
        }

        for (Entry entry : entries) {
            Integer index = indexOfDate.get(entry.date);
            if (index != null) {
                result[index] += entry.minutes;
            }
        }
        return result;
    }
}
