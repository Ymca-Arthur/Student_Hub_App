package com.example.studenthubapp;

import com.google.firebase.firestore.DocumentId;

/** One project or homework item. Each object is one document in Firestore. */
public class Project {

    // Stored in Firestore. Changing these values would break data that is already saved.
    public static final String FRAMEWORK_SCHOOL = "school";
    public static final String FRAMEWORK_COURSE = "course";
    public static final String FRAMEWORK_EXTERNAL = "external";

    @DocumentId
    private String id; // the document's name, filled in by Firestore
    private String title;
    private String dueDate; // yyyy-MM-dd
    private boolean done;
    private String framework;

    /** Firestore needs an empty constructor to build objects from documents. */
    public Project() {
    }

    public Project(String title, String dueDate, String framework) {
        this.title = title;
        this.dueDate = dueDate;
        this.framework = framework;
        this.done = false;
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDueDate() {
        return dueDate;
    }

    public boolean isDone() {
        return done;
    }

    public String getFramework() {
        return framework;
    }

    /**
     * Used by the edit screen: a new Project object starts as "not done", so when we save an edited
     * project with .set() we copy the old done value back in. Otherwise editing would un-tick it.
     */
    public void setDone(boolean done) {
        this.done = done;
    }
}
