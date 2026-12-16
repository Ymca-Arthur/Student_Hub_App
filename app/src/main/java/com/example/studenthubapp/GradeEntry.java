package com.example.studenthubapp;

import com.google.firebase.firestore.DocumentId;

/**
 * One grade the student got (a test, a project, a bagrut part...). Each object is one document in
 * users/{userId}/grades. Called GradeEntry and not Grade so it is clear that it is one row in the list.
 */
public class GradeEntry {

    @DocumentId
    private String id; // the document's name, filled in by Firestore
    private String subject;
    private double score;  // 0 to 100
    private double weight; // how much this grade counts, e.g. 5 for a 5-unit subject
    private String framework; // Frameworks.SCHOOL / COURSE / EXTERNAL
    private String date;      // yyyy-MM-dd

    /**
     * Firestore needs an empty constructor to build objects from documents.
     * The weight starts at 1, so an old document that has no "weight" field still counts once.
     */
    public GradeEntry() {
        weight = 1;
    }

    public GradeEntry(String subject, double score, double weight, String framework, String date) {
        this.subject = subject;
        this.score = score;
        this.weight = weight;
        this.framework = framework;
        this.date = date;
    }

    public String getId() {
        return id;
    }

    public String getSubject() {
        return subject;
    }

    public double getScore() {
        return score;
    }

    public double getWeight() {
        return weight;
    }

    public String getFramework() {
        return framework;
    }

    public String getDate() {
        return date;
    }
}
