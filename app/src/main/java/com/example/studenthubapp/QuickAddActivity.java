package com.example.studenthubapp;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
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
import java.util.Locale;

/**
 * Quick add: the student writes one line ("מבחן במתמטיקה ב-12/1"), taps "Read it", checks the
 * preview, and saves. The reading itself is done by QuickAddParser (plain Java, no Android), and
 * this screen only shows the result and saves it to the right collection.
 */
public class QuickAddActivity extends AppCompatActivity {

    private static final String TAG = "Firestore";

    // Keys for keeping the read result when the phone rotates.
    private static final String KEY_HAS_RESULT = "hasResult";
    private static final String KEY_TYPE = "type";
    private static final String KEY_SUBJECT = "subject";
    private static final String KEY_TITLE = "title";
    private static final String KEY_DATE = "date";
    private static final String KEY_SCORE = "score";

    private EditText inputField;
    private View previewCard;
    private TextView previewText;
    private Button dateButton;

    private QuickAddParser.Result result; // null until the text was read successfully

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_quick_add);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        inputField = findViewById(R.id.quickAddInput);
        previewCard = findViewById(R.id.quickAddPreviewCard);
        previewText = findViewById(R.id.quickAddPreviewText);
        dateButton = findViewById(R.id.quickAddDateButton);

        // After a rotation, bring back what was read (the date may have been fixed by hand).
        if (savedInstanceState != null && savedInstanceState.getBoolean(KEY_HAS_RESULT)) {
            result = new QuickAddParser.Result();
            result.type = savedInstanceState.getString(KEY_TYPE);
            result.subject = savedInstanceState.getString(KEY_SUBJECT, ""); // "" = no subject
            result.title = savedInstanceState.getString(KEY_TITLE);
            result.date = savedInstanceState.getString(KEY_DATE);
            result.score = savedInstanceState.getDouble(KEY_SCORE);
            showPreview();
        }

        findViewById(R.id.quickAddReadButton).setOnClickListener(v -> read());
        dateButton.setOnClickListener(v -> pickDate());
        findViewById(R.id.quickAddSaveButton).setOnClickListener(v -> save());

        // The "Done" key on the keyboard does the same as the "Read it" button.
        inputField.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                read();
                return true;
            }
            return false;
        });
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(KEY_HAS_RESULT, result != null);
        if (result != null) {
            outState.putString(KEY_TYPE, result.type);
            outState.putString(KEY_SUBJECT, result.subject);
            outState.putString(KEY_TITLE, result.title);
            outState.putString(KEY_DATE, result.date);
            outState.putDouble(KEY_SCORE, result.score);
        }
    }

    /** Runs the parser on the text and shows the preview, or says we didn't understand. */
    private void read() {
        result = QuickAddParser.parse(inputField.getText().toString(), DateUtils.today());
        if (result == null) {
            previewCard.setVisibility(View.GONE);
            Toast.makeText(this, R.string.quickadd_not_understood, Toast.LENGTH_LONG).show();
            return;
        }
        showPreview();
    }

    private void showPreview() {
        previewCard.setVisibility(View.VISIBLE);
        previewText.setText(previewLine());
        dateButton.setText(result.date == null ? R.string.quickadd_set_date : R.string.quickadd_change_date);
    }

    /** "Exam · Math · 2027-01-12", "Grade 92 · Chemistry · 2026-12-16"... */
    private String previewLine() {
        String date = result.date != null ? result.date : getString(R.string.quickadd_no_date);
        String subject = !result.subject.isEmpty() ? result.subject : getString(R.string.quickadd_no_subject);

        if (QuickAddParser.TYPE_GRADE.equals(result.type)) {
            return getString(R.string.quickadd_preview_grade,
                    getString(R.string.quickadd_type_grade), formatScore(result.score), subject, date);
        }
        if (QuickAddParser.TYPE_PROJECT.equals(result.type)) {
            // A project has no subject field, so the preview shows its title.
            return getString(R.string.quickadd_preview,
                    getString(R.string.quickadd_type_project), result.title, date);
        }
        return getString(R.string.quickadd_preview,
                getString(R.string.quickadd_type_exam), subject, date);
    }

    /** 92.0 → "92", but 77.5 stays "77.5". */
    private static String formatScore(double score) {
        if (score == Math.floor(score)) {
            return String.valueOf((int) score);
        }
        return String.valueOf(score);
    }

    private void pickDate() {
        if (result == null) {
            return;
        }
        // Open the calendar on the date we read, or on today if there is none.
        Calendar start = DateUtils.parse(result.date);
        if (start == null) {
            start = Calendar.getInstance();
        }
        new DatePickerDialog(this,
                // Months are counted from 0 here, so January is 0.
                (view, year, month, day) -> {
                    result.date = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day);
                    showPreview();
                },
                start.get(Calendar.YEAR),
                start.get(Calendar.MONTH),
                start.get(Calendar.DAY_OF_MONTH))
                .show();
    }

    private void save() {
        if (result == null) {
            return;
        }
        if (!FirestorePaths.isSignedIn()) {
            // Saving needs the user's id (FirestorePaths). Rare: only if sign-in was lost.
            Toast.makeText(this, R.string.not_signed_in, Toast.LENGTH_LONG).show();
            return;
        }
        // The student changed the text after reading it: read again, so we never save old text.
        if (!inputField.getText().toString().trim().equals(result.title)) {
            read();
            Toast.makeText(this, R.string.quickadd_text_changed, Toast.LENGTH_SHORT).show();
            return;
        }
        boolean isProject = QuickAddParser.TYPE_PROJECT.equals(result.type);
        if (!isProject && result.subject.isEmpty()) {
            Toast.makeText(this, R.string.quickadd_subject_missing, Toast.LENGTH_LONG).show();
            return;
        }
        if (result.date == null) {
            Toast.makeText(this, R.string.quickadd_date_missing, Toast.LENGTH_SHORT).show();
            pickDate();
            return;
        }

        // Quick add is for everyday school work, so the framework is always School.
        // As in the other forms, we don't wait for the server: Firestore updates the phone at once.
        if (QuickAddParser.TYPE_EXAM.equals(result.type)) {
            Exam exam = new Exam(result.subject, result.date, "", Frameworks.SCHOOL);
            // .document() with no name makes a new empty document and gives us its id now,
            // before saving. The reminder needs that id, and .add() would only give it later.
            DocumentReference ref = FirestorePaths.exams().document();
            ref.set(exam).addOnFailureListener(e -> Log.e(TAG, "Saving the exam failed", e));
            ReminderScheduler.scheduleExam(this, ref.getId(), exam);
        } else if (isProject) {
            FirestorePaths.projects()
                    .add(new Project(result.title, result.date, Frameworks.SCHOOL))
                    .addOnFailureListener(e -> Log.e(TAG, "Saving the project failed", e));
        } else {
            // Weight 1: a normal grade. It can be changed later on the grades screen.
            FirestorePaths.grades()
                    .add(new GradeEntry(result.subject, result.score, 1, Frameworks.SCHOOL, result.date))
                    .addOnFailureListener(e -> Log.e(TAG, "Saving the grade failed", e));
        }
        Toast.makeText(this, R.string.quickadd_saved, Toast.LENGTH_SHORT).show();
        finish();
    }
}
