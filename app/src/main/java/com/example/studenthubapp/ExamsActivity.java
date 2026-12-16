package com.example.studenthubapp;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.List;

/** The list of exams, read live from Firestore. Upcoming exams by default, past exams with the switch. */
public class ExamsActivity extends AppCompatActivity implements ExamAdapter.Listener {

    private static final String TAG = "Firestore";
    private static final String KEY_SHOW_PAST = "showPast";

    private ExamAdapter adapter;
    private ListenerRegistration registration;
    private TextView emptyText;
    private boolean showPast; // false = upcoming exams, true = past exams

    // Asks the user to allow notifications (Android 13+). It must be created before the screen
    // starts, which is why it is a field and not made inside a method.
    private final ActivityResultLauncher<String> notificationPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (!granted) {
                    Toast.makeText(this, R.string.exam_notifications_off, Toast.LENGTH_LONG).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_exams);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        adapter = new ExamAdapter(this);
        RecyclerView recyclerView = findViewById(R.id.examRecyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        emptyText = findViewById(R.id.examEmptyText);

        // The screen is rebuilt when the phone rotates, so bring the switch's state back.
        if (savedInstanceState != null) {
            showPast = savedInstanceState.getBoolean(KEY_SHOW_PAST);
        }
        // CompoundButton is the parent class of every on/off view (Switch, SwitchCompat, MaterialSwitch,
        // CheckBox), so this line keeps working whichever one the layout uses.
        CompoundButton showPastSwitch = findViewById(R.id.examShowPastSwitch);
        showPastSwitch.setChecked(showPast);
        showPastSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            showPast = isChecked;
            startListening(); // a different question for Firestore, so a new listener
        });

        findViewById(R.id.addExamButton).setOnClickListener(v ->
                startActivity(new Intent(this, AddExamActivity.class)));

        // Only the first time the screen opens, not after every rotation.
        if (savedInstanceState == null) {
            askForNotificationPermission();
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(KEY_SHOW_PAST, showPast);
    }

    // Start listening when the screen becomes visible.
    @Override
    protected void onStart() {
        super.onStart();
        startListening();
    }

    // Stop listening when the screen is hidden.
    @Override
    protected void onStop() {
        super.onStop();
        stopListening();
    }

    /**
     * Listens to the upcoming or the past exams, depending on the switch.
     * Both queries filter and sort on the same field ("date"), so Firestore needs no extra index.
     */
    private void startListening() {
        stopListening(); // remove the old listener first, or both would update the list
        if (!FirestorePaths.isSignedIn()) {
            finish(); // every screen needs a signed-in user; MainActivity signs in first
            return;
        }

        String today = DateUtils.today();
        Query query;
        if (showPast) {
            query = FirestorePaths.exams()
                    .whereLessThan("date", today)
                    .orderBy("date", Query.Direction.DESCENDING); // most recent first
        } else {
            query = FirestorePaths.exams()
                    .whereGreaterThanOrEqualTo("date", today)
                    .orderBy("date"); // soonest first
        }
        registration = query.addSnapshotListener((snapshot, error) -> {
            if (error != null) {
                Log.e(TAG, "Loading exams failed", error);
                Toast.makeText(this, R.string.exam_load_failed, Toast.LENGTH_LONG).show();
                return;
            }
            showExams(snapshot);
        });
    }

    private void stopListening() {
        if (registration != null) {
            registration.remove();
            registration = null;
        }
    }

    /** Runs once at the start, then again after every change. */
    private void showExams(QuerySnapshot snapshot) {
        List<Exam> exams;
        try {
            exams = snapshot.toObjects(Exam.class);
        } catch (RuntimeException e) {
            // One document with a wrong field type would crash the whole app without this.
            Log.e(TAG, "An exam document has the wrong shape", e);
            Toast.makeText(this, R.string.exam_load_failed, Toast.LENGTH_LONG).show();
            exams = new ArrayList<>();
        }
        adapter.setExams(exams);

        emptyText.setText(showPast ? R.string.exam_empty_past : R.string.exam_empty_upcoming);
        emptyText.setVisibility(exams.isEmpty() ? View.VISIBLE : View.GONE);

        // Alarms are wiped when the phone restarts, so set them again each time the list loads.
        // Setting an alarm that already exists just replaces it, so doing it twice is harmless.
        if (!showPast) {
            for (Exam exam : exams) {
                ReminderScheduler.scheduleExam(this, exam.getId(), exam);
            }
        }
    }

    /** From Android 13 an app must ask before it shows notifications. Older phones allow them. */
    private void askForNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }

    /** Tapping a row opens the same form as "Add exam", filled in, in edit mode. */
    @Override
    public void onExamClicked(Exam exam) {
        Intent intent = new Intent(this, AddExamActivity.class);
        intent.putExtra(AddExamActivity.EXTRA_ID, exam.getId());
        intent.putExtra(AddExamActivity.EXTRA_SUBJECT, exam.getSubject());
        intent.putExtra(AddExamActivity.EXTRA_DATE, exam.getDate());
        intent.putExtra(AddExamActivity.EXTRA_TOPICS, exam.getTopics());
        intent.putExtra(AddExamActivity.EXTRA_FRAMEWORK, exam.getFramework());
        int sessions = exam.getStudyDates() == null ? 0 : exam.getStudyDates().size();
        intent.putExtra(AddExamActivity.EXTRA_SESSIONS, sessions);
        startActivity(intent);
    }

    @Override
    public void onDeleteClicked(Exam exam) {
        new AlertDialog.Builder(this)
                .setMessage(getString(R.string.exam_delete_question, exam.getSubject()))
                .setPositiveButton(R.string.delete, (dialog, which) -> delete(exam))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void delete(Exam exam) {
        // Remove the reminders too, or the phone would remind about an exam that no longer exists.
        ReminderScheduler.cancelExam(this, exam.getId());
        FirestorePaths.exams()
                .document(exam.getId())
                .delete()
                .addOnFailureListener(e -> Log.e(TAG, "Deleting the exam failed", e));
    }
}
