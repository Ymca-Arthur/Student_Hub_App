package com.example.studenthubapp;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import java.util.Calendar;
import java.util.List;

/**
 * Sets the phone's alarms that remind the student about an exam.
 * AlarmManager wakes our ReminderReceiver at a set time, even when the app is closed,
 * and the receiver shows the notification.
 */
public class ReminderScheduler {

    /** Most study-day alarms per exam. Alarm numbers 0..MAX_STUDY_ALARMS belong to one exam. */
    private static final int MAX_STUDY_ALARMS = 20;

    private static final int EXAM_EVE_HOUR = 18; // 18:00 the evening before the exam
    private static final int STUDY_DAY_HOUR = 16; // 16:00 on each study day

    /**
     * Sets (or resets) every alarm for one exam:
     * alarm 0 = the evening before the exam, alarms 1..n = the planned study days.
     * Times that have already passed are skipped.
     */
    public static void scheduleExam(Context context, String examId, Exam exam) {
        // Clear the old alarms first: after an edit, a study day may have been removed.
        cancelExam(context, examId);

        String subject = exam.getSubject();

        // (1) The evening before the exam.
        Calendar eve = timeOn(DateUtils.addDays(exam.getDate(), -1), EXAM_EVE_HOUR);
        if (eve != null) {
            set(context, examId, 0, eve,
                    context.getString(R.string.exam_reminder_tomorrow_title, subject),
                    context.getString(R.string.exam_reminder_tomorrow_text));
        }

        // (2) One alarm on each planned study day.
        List<String> studyDates = exam.getStudyDates();
        if (studyDates == null) {
            return;
        }
        for (int i = 0; i < studyDates.size() && i < MAX_STUDY_ALARMS; i++) {
            String studyDate = studyDates.get(i);
            Calendar time = timeOn(studyDate, STUDY_DAY_HOUR);
            if (time == null) {
                continue; // not a valid date, skip it
            }
            int daysToExam = daysBetween(studyDate, exam.getDate());
            String text = daysToExam == 1
                    ? context.getString(R.string.exam_reminder_study_text_tomorrow)
                    : context.getString(R.string.exam_reminder_study_text, daysToExam);
            set(context, examId, i + 1, time,
                    context.getString(R.string.exam_reminder_study_title, subject), text);
        }
    }

    /** Removes every alarm of one exam (used when the exam is deleted, or before setting new ones). */
    public static void cancelExam(Context context, String examId) {
        AlarmManager alarmManager = context.getSystemService(AlarmManager.class);
        for (int index = 0; index <= MAX_STUDY_ALARMS; index++) {
            // An alarm is found by its PendingIntent: same receiver + same request code.
            // The extras do not matter for finding it.
            PendingIntent pendingIntent = PendingIntent.getBroadcast(context,
                    requestCode(examId, index),
                    new Intent(context, ReminderReceiver.class),
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            alarmManager.cancel(pendingIntent);
            pendingIntent.cancel();
        }
    }

    /** Sets one alarm, unless its time has already passed. */
    private static void set(Context context, String examId, int index, Calendar time,
                            String title, String text) {
        if (time.getTimeInMillis() <= System.currentTimeMillis()) {
            return; // too late for this one
        }
        int code = requestCode(examId, index);
        Intent intent = new Intent(context, ReminderReceiver.class);
        intent.putExtra(ReminderReceiver.EXTRA_ID, code);
        intent.putExtra(ReminderReceiver.EXTRA_TITLE, title);
        intent.putExtra(ReminderReceiver.EXTRA_TEXT, text);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(context, code, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        AlarmManager alarmManager = context.getSystemService(AlarmManager.class);
        // set() is an "inexact" alarm: Android may deliver it a few minutes late to save battery.
        // That is fine for a reminder, and it needs no special permission (exact alarms do).
        // RTC_WAKEUP = a clock time, and wake the phone up if it is asleep.
        alarmManager.set(AlarmManager.RTC_WAKEUP, time.getTimeInMillis(), pendingIntent);
    }

    /**
     * A number that is the same every time for the same exam and alarm, so the alarm can be
     * replaced or cancelled later. hashCode() turns the exam's id (text) into a number.
     */
    private static int requestCode(String examId, int index) {
        return examId.hashCode() + index;
    }

    /** The given "yyyy-MM-dd" day at hour:00, or null if the date is not valid. */
    private static Calendar timeOn(String date, int hour) {
        Calendar calendar = DateUtils.parse(date);
        if (calendar == null) {
            return null;
        }
        calendar.set(Calendar.HOUR_OF_DAY, hour);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        return calendar;
    }

    /** Whole days from one "yyyy-MM-dd" date to another (both valid). */
    private static int daysBetween(String from, String to) {
        Calendar start = DateUtils.parse(from);
        Calendar end = DateUtils.parse(to);
        if (start == null || end == null) {
            return 0;
        }
        long millis = end.getTimeInMillis() - start.getTimeInMillis();
        // Math.round for the same reason as in DateUtils.daysUntil: some days are 23 or 25 hours.
        return (int) Math.round(millis / (24.0 * 60 * 60 * 1000));
    }
}
