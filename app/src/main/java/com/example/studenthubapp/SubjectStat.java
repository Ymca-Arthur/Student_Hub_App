package com.example.studenthubapp;

/**
 * One row of the "per subject" list on the statistics screen.
 * This is NOT a Firestore document: the screen makes these objects itself by adding up
 * the study sessions (StatsCalculator.minutesPerSubject).
 */
public class SubjectStat {

    private final String subject;
    private final int minutes;

    public SubjectStat(String subject, int minutes) {
        this.subject = subject;
        this.minutes = minutes;
    }

    public String getSubject() {
        return subject;
    }

    public int getMinutes() {
        return minutes;
    }
}
