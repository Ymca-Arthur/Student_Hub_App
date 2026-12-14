package com.example.studenthubapp;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.FirebaseFirestore;

/** The one place that knows where data lives in Firestore. */
public class FirestorePaths {

    /** users/{userId}/projects. Call only after sign-in (MainActivity checks this). */
    public static CollectionReference projects() {
        String userId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        return FirebaseFirestore.getInstance()
                .collection("users")
                .document(userId)
                .collection("projects");
    }
}
