package com.example.studenthubapp;

import com.google.firebase.firestore.DocumentId;

/**
 * One lesson in the weekly timetable, for example "Math, Sunday 08:00-08:45, room 12".
 * Each object is one document in users/{userId}/schedule.
 * The same lesson happens every week, so we save the day of the week, not a date.
 */
public class ScheduleEntry {

    @DocumentId
    private String id; // the document's name, filled in by Firestore
    private String subject;
    private int dayOfWeek;    // 1 = Sunday ... 6 = Friday (the same numbers as java.util.Calendar)
    private String startTime; // "HH:mm"
    private String endTime;   // "HH:mm"
    private String room;      // may be empty
    private String teacher;   // may be empty
    private String framework; // Frameworks.SCHOOL / COURSE / EXTERNAL

    /** Firestore needs an empty constructor to build objects from documents. */
    public ScheduleEntry() {
    }

    public ScheduleEntry(String subject, int dayOfWeek, String startTime, String endTime,
                         String room, String teacher, String framework) {
        this.subject = subject;
        this.dayOfWeek = dayOfWeek;
        this.startTime = startTime;
        this.endTime = endTime;
        this.room = room;
        this.teacher = teacher;
        this.framework = framework;
    }

    public String getId() {
        return id;
    }

    public String getSubject() {
        return subject;
    }

    public int getDayOfWeek() {
        return dayOfWeek;
    }

    public String getStartTime() {
        return startTime;
    }

    public String getEndTime() {
        return endTime;
    }

    public String getRoom() {
        return room;
    }

    public String getTeacher() {
        return teacher;
    }

    public String getFramework() {
        return framework;
    }
}
