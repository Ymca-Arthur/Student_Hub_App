package com.example.studenthubapp;

import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.Exclude;

import java.util.ArrayList;
import java.util.List;

/** One upcoming (or past) exam. Each object is one document in users/{userId}/exams. */
public class Exam {

    @DocumentId
    private String id; // the document's name, filled in by Firestore
    private String subject;
    private String date; // yyyy-MM-dd, so orderBy("date") sorts by day
    private String topics; // what the exam covers; may be empty
    private String framework; // Frameworks.SCHOOL / COURSE / EXTERNAL
    private List<String> studyDates = new ArrayList<>(); // planned study days, yyyy-MM-dd

    /** Firestore needs an empty constructor to build objects from documents. */
    public Exam() {
    }

    public Exam(String subject, String date, String topics, String framework) {
        this.subject = subject;
        this.date = date;
        this.topics = topics;
        this.framework = framework;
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

    public String getTopics() {
        return topics;
    }

    public String getFramework() {
        return framework;
    }

    public List<String> getStudyDates() {
        return studyDates;
    }

    public void setStudyDates(List<String> studyDates) {
        this.studyDates = studyDates;
    }

    /**
     * Days from today until the exam: 0 = today, 1 = tomorrow, negative = already passed.
     * It is worked out from the date every time, so it is never saved:
     * {@code @Exclude} tells Firestore to skip this method.
     */
    @Exclude
    public int daysLeft() {
        return DateUtils.daysUntil(date);
    }
}
