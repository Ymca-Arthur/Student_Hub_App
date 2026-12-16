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

import java.util.Calendar;

/**
 * A form for one grade. With no extras it adds a new grade; with the extra "id" it edits that grade
 * (the list screen puts the grade's fields in the Intent too, so the form can be filled in).
 */
public class AddGradeActivity extends AppCompatActivity {

    // Names of the Intent extras. GradesActivity uses the same constants, so a typo cannot split them.
    public static final String EXTRA_ID = "id";
    public static final String EXTRA_SUBJECT = "subject";
    public static final String EXTRA_SCORE = "score";
    public static final String EXTRA_WEIGHT = "weight";
    public static final String EXTRA_FRAMEWORK = "framework";
    public static final String EXTRA_DATE = "date";

    private static final String KEY_DATE = "date";

    private AutoCompleteTextView subjectInput;
    private EditText scoreInput;
    private EditText weightInput;
    private Button dateButton;
    private RadioGroup frameworkGroup;

    private String gradeId; // null for a new grade, the document id when editing
    private String date;    // yyyy-MM-dd

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_add_grade);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        subjectInput = findViewById(R.id.gradeSubjectInput);
        scoreInput = findViewById(R.id.gradeScoreInput);
        weightInput = findViewById(R.id.gradeWeightInput);
        dateButton = findViewById(R.id.gradeDateButton);
        frameworkGroup = findViewById(R.id.frameworkGroup); // comes from include_framework_group.xml

        Subjects.attachSuggestions(this, subjectInput);

        gradeId = getIntent().getStringExtra(EXTRA_ID);
        if (gradeId != null) {
            TextView titleText = findViewById(R.id.gradeFormTitle);
            titleText.setText(R.string.grade_edit_title);
        }

        if (savedInstanceState != null) {
            // The phone was rotated. The text fields bring their own text back; the date we keep ourselves.
            showDate(savedInstanceState.getString(KEY_DATE));
        } else if (gradeId != null) {
            fillForm();
        } else {
            showDate(DateUtils.today()); // a new grade is usually from today
        }

        dateButton.setOnClickListener(v -> pickDate());
        findViewById(R.id.gradeSaveButton).setOnClickListener(v -> save());
    }

    /** Puts the grade we are editing into the fields. */
    private void fillForm() {
        subjectInput.setText(getIntent().getStringExtra(EXTRA_SUBJECT));
        scoreInput.setText(GradeCalculator.formatNumber(
                getIntent().getDoubleExtra(EXTRA_SCORE, 0)));
        weightInput.setText(GradeCalculator.formatNumber(
                getIntent().getDoubleExtra(EXTRA_WEIGHT, 1)));
        frameworkGroup.check(Frameworks.radioId(getIntent().getStringExtra(EXTRA_FRAMEWORK)));
        String savedDate = getIntent().getStringExtra(EXTRA_DATE);
        showDate(savedDate != null ? savedDate : DateUtils.today());
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(KEY_DATE, date);
    }

    private void pickDate() {
        // Open the picker on the chosen date (or today, if the text is broken).
        Calendar start = DateUtils.parse(date);
        if (start == null) {
            start = Calendar.getInstance();
        }
        new DatePickerDialog(this,
                // Months are counted from 0 here (January is 0). Calendar counts the same way, so we pass it in as is.
                (view, year, month, day) -> {
                    Calendar picked = Calendar.getInstance();
                    picked.set(year, month, day);
                    showDate(DateUtils.format(picked));
                },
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

        // Text to number. parseDouble throws NumberFormatException for "" or "abc", so we catch it.
        double score;
        try {
            score = Double.parseDouble(scoreInput.getText().toString().trim());
        } catch (NumberFormatException e) {
            scoreInput.setError(getString(R.string.grade_score_invalid));
            return;
        }
        if (score < 0 || score > 100) {
            scoreInput.setError(getString(R.string.grade_score_invalid));
            return;
        }

        double weight;
        try {
            weight = Double.parseDouble(weightInput.getText().toString().trim());
        } catch (NumberFormatException e) {
            weightInput.setError(getString(R.string.grade_weight_invalid));
            return;
        }
        if (weight <= 0) {
            weightInput.setError(getString(R.string.grade_weight_invalid));
            return;
        }

        if (date == null) {
            date = DateUtils.today();
        }

        GradeEntry grade = new GradeEntry(subject, score, weight,
                Frameworks.fromRadioId(frameworkGroup.getCheckedRadioButtonId()), date);

        // We don't wait for the server: Firestore updates the list on the phone right away.
        if (gradeId == null) {
            FirestorePaths.grades()
                    .add(grade)
                    .addOnFailureListener(e -> Log.e("Firestore", "Saving the grade failed", e));
        } else {
            // set() on the same document replaces the old grade with the new values.
            FirestorePaths.grades()
                    .document(gradeId)
                    .set(grade)
                    .addOnFailureListener(e -> Log.e("Firestore", "Updating the grade failed", e));
        }
        finish(); // close the form and go back to the list
    }
}
