package com.example.studenthubapp;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.FirebaseFirestore;

/**
 * The one place that knows where data lives in Firestore.
 * Every collection is under users/{userId}, so the Security Rules can keep each user's data private.
 * Call these only after sign-in (MainActivity checks this before opening a screen).
 */
public class FirestorePaths {

    /** users/{userId}/projects */
    public static CollectionReference projects() {
        return userCollection("projects");
    }

    /** users/{userId}/exams */
    public static CollectionReference exams() {
        return userCollection("exams");
    }

    /** users/{userId}/grades */
    public static CollectionReference grades() {
        return userCollection("grades");
    }

    /** users/{userId}/schedule: one document per lesson in the weekly timetable */
    public static CollectionReference schedule() {
        return userCollection("schedule");
    }

    /** users/{userId}/studySessions: one document per finished 25-minute focus block */
    public static CollectionReference studySessions() {
        return userCollection("studySessions");
    }

    /**
     * True when someone is signed in. Screens check this in onStart (and forms before saving),
     * because the paths below need the user's id.
     */
    public static boolean isSignedIn() {
        return FirebaseAuth.getInstance().getCurrentUser() != null;
    }

    private static CollectionReference userCollection(String name) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            // A clear message in Logcat instead of a bare NullPointerException.
            throw new IllegalStateException("Not signed in: check FirestorePaths.isSignedIn() first");
        }
        String userId = user.getUid();
        return FirebaseFirestore.getInstance()
                .collection("users")
                .document(userId)
                .collection(name);
    }
}
