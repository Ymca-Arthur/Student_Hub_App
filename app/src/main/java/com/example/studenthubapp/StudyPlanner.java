package com.example.studenthubapp;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * Plans the study days before an exam.
 * Plain Java only (no Android, no Firebase), so this logic can be tested on a computer
 * without a phone.
 */
public class StudyPlanner {

    /**
     * Spreads up to {@code sessions} study days evenly between tomorrow and the day before the exam
     * (both included). Saturdays are skipped, because the student keeps Shabbat.
     *
     * @param today    today's date, "yyyy-MM-dd" (a parameter, not DateUtils.today(), so tests can pick it)
     * @param examDate the exam's date, "yyyy-MM-dd"
     * @param sessions how many study days the student wants; 0 means no plan
     * @return the study days, sorted from earliest to latest, with no repeats.
     *         Empty when the exam is today, tomorrow or already passed, or a date is not valid.
     */
    public static List<String> plan(String today, String examDate, int sessions) {
        List<String> result = new ArrayList<>();
        if (sessions <= 0 || DateUtils.parse(today) == null || DateUtils.parse(examDate) == null) {
            return result;
        }

        // Step 1: collect every free day from tomorrow up to the day before the exam.
        // "yyyy-MM-dd" text sorts like the dates themselves, so compareTo() < 0 means "earlier than".
        List<String> freeDays = new ArrayList<>();
        String day = DateUtils.addDays(today, 1);
        while (day.compareTo(examDate) < 0) {
            if (DateUtils.dayOfWeek(day) != Calendar.SATURDAY) {
                freeDays.add(day);
            }
            day = DateUtils.addDays(day, 1);
        }

        // Step 2: not enough free days? Then study on every one of them.
        // (This also covers an exam today or tomorrow: there are no free days, so the list is empty.)
        int n = freeDays.size();
        if (n <= sessions) {
            return freeDays;
        }

        // Step 3: more free days than sessions, so spread them out.
        // The spacing math: cut the n free days into `sessions` blocks of (about) equal size,
        // and study on the LAST day of each block. Block number i (counting from 0) ends at
        // position (i + 1) * n / sessions - 1 in the list (integer division rounds down).
        // Example: n = 10 free days, 4 sessions -> positions 1, 4, 6, 9.
        // The last session is always position n - 1, the day before the exam, which is when
        // revision helps most. Because n > sessions, each block has at least one day, so no
        // position repeats and the result is already sorted.
        for (int i = 0; i < sessions; i++) {
            int position = (i + 1) * n / sessions - 1;
            result.add(freeDays.get(position));
        }
        return result;
    }
}
