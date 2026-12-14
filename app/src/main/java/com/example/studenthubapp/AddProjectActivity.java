package com.example.studenthubapp;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.Calendar;
import java.util.Locale;

/** A form that saves one new project. */
public class AddProjectActivity extends AppCompatActivity {

    private static final String KEY_DUE_DATE = "dueDate";

    private EditText titleInput;
    private Button dateButton;
    private RadioGroup frameworkGroup;
    private String dueDate; // null until the user picks a date

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_add_project);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        titleInput = findViewById(R.id.titleInput);
        dateButton = findViewById(R.id.dateButton);
        frameworkGroup = findViewById(R.id.frameworkGroup);

        // The screen is rebuilt when the phone rotates, so bring the chosen date back.
        if (savedInstanceState != null) {
            showDueDate(savedInstanceState.getString(KEY_DUE_DATE));
        }

        dateButton.setOnClickListener(v -> pickDate());
        findViewById(R.id.saveButton).setOnClickListener(v -> save());
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(KEY_DUE_DATE, dueDate);
    }

    private void pickDate() {
        Calendar today = Calendar.getInstance();
        new DatePickerDialog(this,
                // Months are counted from 0 here, so January is 0.
                (view, year, month, day) -> showDueDate(
                        String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day)),
                today.get(Calendar.YEAR),
                today.get(Calendar.MONTH),
                today.get(Calendar.DAY_OF_MONTH))
                .show();
    }

    private void showDueDate(String date) {
        dueDate = date;
        if (date != null) {
            dateButton.setText(date);
        }
    }

    private void save() {
        String title = titleInput.getText().toString().trim();
        if (title.isEmpty()) {
            titleInput.setError(getString(R.string.title_missing));
            return;
        }
        if (dueDate == null) {
            Toast.makeText(this, R.string.date_missing, Toast.LENGTH_SHORT).show();
            return;
        }

        // We don't wait for the server: Firestore updates the list on the phone right away.
        FirestorePaths.projects()
                .add(new Project(title, dueDate, selectedFramework()))
                .addOnFailureListener(e -> Log.e("Firestore", "Saving the project failed", e));
        finish(); // close the form and go back to the list
    }

    private String selectedFramework() {
        int checkedId = frameworkGroup.getCheckedRadioButtonId();
        if (checkedId == R.id.courseRadio) {
            return Project.FRAMEWORK_COURSE;
        }
        if (checkedId == R.id.externalRadio) {
            return Project.FRAMEWORK_EXTERNAL;
        }
        return Project.FRAMEWORK_SCHOOL;
    }
}
