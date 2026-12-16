package com.example.studenthubapp;

import com.google.firebase.firestore.DocumentId;

/**
 * One finished focus block of the 25-5 timer. Each object is one document in
 * users/{userId}/studySessions. The statistics screen adds these up.
 */
public class StudySession {

    @DocumentId
    private String id; // the document's name, filled in by Firestore
    private String subject;
    private String date; // yyyy-MM-dd, the day the block finished
    private int minutes; // how long the focus block was (25 or 50)
    private long startedAt; // System.currentTimeMillis() when the block started

    /** Firestore needs an empty constructor to build objects from documents. */
    public StudySession() {
    }

    public StudySession(String subject, String date, int minutes, long startedAt) {
        this.subject = subject;
        this.date = date;
        this.minutes = minutes;
        this.startedAt = startedAt;
    }

    public String getId() {
        return id;
    }

    public String getSubject() {
        return subject;
    }

    public String getDate() {
        return date;
    }

    public int getMinutes() {
        return minutes;
    }

    public long getStartedAt() {
        return startedAt;
    }
}
