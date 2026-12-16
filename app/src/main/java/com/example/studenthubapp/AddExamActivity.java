package com.example.studenthubapp;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.util.Log;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.firestore.DocumentReference;

import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/**
 * A form that saves one exam and plans its study days.
 * The same screen edits an exam when it is opened with the extra "id" (and the exam's fields).
 */
public class AddExamActivity extends AppCompatActivity {

    // Names of the Intent extras ExamsActivity sends in edit mode.
    public static final String EXTRA_ID = "id";
    public static final String EXTRA_SUBJECT = "subject";
    public static final String EXTRA_DATE = "date";
    public static final String EXTRA_TOPICS = "topics";
    public static final String EXTRA_FRAMEWORK = "framework";
    public static final String EXTRA_SESSIONS = "sessions";

    private static final String KEY_DATE = "date";
    private static final int DEFAULT_SESSIONS = 4;
    private static final int MAX_SESSIONS = 20; // ReminderScheduler sets at most 20 study alarms

    private AutoCompleteTextView subjectInput;
    private Button dateButton;
    private EditText topicsInput;
    private RadioGroup frameworkGroup;
    private EditText sessionsInput;
    private String date; // null until the user picks a date
    private String examId; // null for a new exam, the document's id when editing

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_add_exam);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        subjectInput = findViewById(R.id.examSubjectInput);
        dateButton = findViewById(R.id.examDateButton);
        topicsInput = findViewById(R.id.examTopicsInput);
        frameworkGroup = findViewById(R.id.frameworkGroup); // from include_framework_group.xml
        sessionsInput = findViewById(R.id.examSessionsInput);

        Subjects.attachSuggestions(this, subjectInput);

        examId = getIntent().getStringExtra(EXTRA_ID);
        if (examId != null) {
            TextView formTitle = findViewById(R.id.examFormTitle);
            formTitle.setText(R.string.exam_edit_title);
        }

        if (savedInstanceState != null) {
            // The screen is rebuilt when the phone rotates. Android brings back the typed text
            // by itself, but not our "date" field, so we saved it in onSaveInstanceState.
            showDate(savedInstanceState.getString(KEY_DATE));
        } else if (examId != null) {
            fillForm(); // edit mode, first time: show the exam's saved values
        } else {
            sessionsInput.setText(String.valueOf(DEFAULT_SESSIONS));
        }

        dateButton.setOnClickListener(v -> pickDate());
        findViewById(R.id.examSaveButton).setOnClickListener(v -> save());
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(KEY_DATE, date);
    }

    /** Puts the values from the Intent into the form (edit mode). */
    private void fillForm() {
        subjectInput.setText(getIntent().getStringExtra(EXTRA_SUBJECT));
        showDate(getIntent().getStringExtra(EXTRA_DATE));
        topicsInput.setText(getIntent().getStringExtra(EXTRA_TOPICS));
        frameworkGroup.check(Frameworks.radioId(getIntent().getStringExtra(EXTRA_FRAMEWORK)));
        sessionsInput.setText(String.valueOf(getIntent().getIntExtra(EXTRA_SESSIONS, DEFAULT_SESSIONS)));
    }

    private void pickDate() {
        // Open the calendar on the chosen date, or on today if none was chosen yet.
        Calendar start = DateUtils.parse(date);
        if (start == null) {
            start = Calendar.getInstance();
        }
        new DatePickerDialog(this,
                // Months are counted from 0 here, so January is 0.
                (view, year, month, day) -> showDate(
                        String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day)),
                start.get(Calendar.YEAR),
                start.get(Calendar.MONTH),
                start.get(Calendar.DAY_OF_MONTH))
                .show();
    }

    private void showDate(String newDate) {
        date = newDate;
        if (newDate != null) {
            dateButton.setText(newDate);
        }
    }

    private void save() {
        if (!FirestorePaths.isSignedIn()) {
            // Saving needs the user's id (FirestorePaths). Rare: only if sign-in was lost.
            Toast.makeText(this, R.string.not_signed_in, Toast.LENGTH_LONG).show();
            return;
        }
        String subject = subjectInput.getText().toString().trim();
        if (subject.isEmpty()) {
            subjectInput.setError(getString(R.string.subject_missing));
            return;
        }
        if (date == null) {
            Toast.makeText(this, R.string.exam_date_missing, Toast.LENGTH_SHORT).show();
            return;
        }
        String today = DateUtils.today();
        // A new exam cannot be in the past. An old exam can still be edited (e.g. to fix a typo).
        // "yyyy-MM-dd" text compares like dates, so compareTo() < 0 means "before today".
        if (examId == null && date.compareTo(today) < 0) {
            Toast.makeText(this, R.string.exam_date_in_past, Toast.LENGTH_SHORT).show();
            return;
        }
        int sessions = readSessions();
        if (sessions > MAX_SESSIONS) {
            sessionsInput.setError(getString(R.string.exam_sessions_too_many, MAX_SESSIONS));
            return;
        }

        String topics = topicsInput.getText().toString().trim();
        String framework = Frameworks.fromRadioId(frameworkGroup.getCheckedRadioButtonId());
        Exam exam = new Exam(subject, date, topics, framework);
        List<String> studyDates = StudyPlanner.plan(today, date, sessions);
        exam.setStudyDates(studyDates);

        // We don't wait for the server: Firestore updates the list on the phone right away.
        String savedId;
        if (examId == null) {
            // document() with no name makes a new random id now, so we know it before saving
            // and can use it for the reminders.
            DocumentReference ref = FirestorePaths.exams().document();
            ref.set(exam).addOnFailureListener(e -> Log.e("Firestore", "Saving the exam failed", e));
            savedId = ref.getId();
        } else {
            // set() on an existing id replaces the whole document with the new values.
            FirestorePaths.exams().document(examId).set(exam)
                    .addOnFailureListener(e -> Log.e("Firestore", "Saving the exam failed", e));
            savedId = examId;
        }
        ReminderScheduler.scheduleExam(this, savedId, exam);

        // Tell the student what the planner did (it may plan fewer days than asked for).
        if (sessions > 0 && studyDates.isEmpty()) {
            Toast.makeText(this, R.string.exam_plan_none, Toast.LENGTH_LONG).show();
        } else if (sessions > 0) {
            Toast.makeText(this, getString(R.string.exam_plan_result, studyDates.size()),
                    Toast.LENGTH_SHORT).show();
        }
        finish(); // close the form and go back to the list
    }

    /** The number in "Study days to plan". Empty counts as 0 (no plan). */
    private int readSessions() {
        String text = sessionsInput.getText().toString().trim();
        if (text.isEmpty()) {
            return 0;
        }
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            return 0; // inputType="number" allows digits only, so this should not happen
        }
    }
}
