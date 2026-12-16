package com.example.studenthubapp;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.util.Log;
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
import java.util.Locale;

/**
 * A form that saves one project. It has two modes:
 * - Add: opened with no extras, saves a new document with .add().
 * - Edit: opened with the extra "id" (and the old values), fills the form and overwrites that
 *   document with .document(id).set(...).
 */
public class AddProjectActivity extends AppCompatActivity {

    // The names of the Intent extras. ProjectsActivity uses the same constants, so a typo
    // can't make the two screens disagree.
    public static final String EXTRA_ID = "id";
    public static final String EXTRA_TITLE = "title";
    public static final String EXTRA_DUE_DATE = "dueDate";
    public static final String EXTRA_FRAMEWORK = "framework";
    public static final String EXTRA_DONE = "done";

    private static final String KEY_DUE_DATE = "dueDate";

    private EditText titleInput;
    private Button dateButton;
    private RadioGroup frameworkGroup;
    private String dueDate; // null until the user picks a date
    private String projectId; // null when adding a new project
    private boolean done; // kept from the old project when editing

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

        projectId = getIntent().getStringExtra(EXTRA_ID);
        done = getIntent().getBooleanExtra(EXTRA_DONE, false);
        if (projectId != null) {
            TextView heading = findViewById(R.id.addProjectHeading);
            heading.setText(R.string.edit_project);
        }

        if (savedInstanceState != null) {
            // The screen is rebuilt when the phone rotates, so bring the chosen date back.
            // (The title box and the radio buttons bring back their own state.)
            showDueDate(savedInstanceState.getString(KEY_DUE_DATE));
        } else if (projectId != null) {
            // First time the edit screen opens: fill the form with the old values.
            titleInput.setText(getIntent().getStringExtra(EXTRA_TITLE));
            frameworkGroup.check(Frameworks.radioId(getIntent().getStringExtra(EXTRA_FRAMEWORK)));
            showDueDate(getIntent().getStringExtra(EXTRA_DUE_DATE));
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
        // Open the calendar on the chosen date if there is one, otherwise on today.
        Calendar start = DateUtils.parse(dueDate);
        if (start == null) {
            start = Calendar.getInstance();
        }
        new DatePickerDialog(this,
                // Months are counted from 0 here, so January is 0.
                (view, year, month, day) -> showDueDate(
                        String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day)),
                start.get(Calendar.YEAR),
                start.get(Calendar.MONTH),
                start.get(Calendar.DAY_OF_MONTH))
                .show();
    }

    private void showDueDate(String date) {
        dueDate = date;
        if (date != null) {
            dateButton.setText(date);
        }
    }

    private void save() {
        if (!FirestorePaths.isSignedIn()) {
            // Saving needs the user's id (FirestorePaths). Rare: only if sign-in was lost.
            Toast.makeText(this, R.string.not_signed_in, Toast.LENGTH_LONG).show();
            return;
        }
        String title = titleInput.getText().toString().trim();
        if (title.isEmpty()) {
            titleInput.setError(getString(R.string.title_missing));
            return;
        }
        if (dueDate == null) {
            Toast.makeText(this, R.string.date_missing, Toast.LENGTH_SHORT).show();
            return;
        }

        Project project = new Project(title, dueDate,
                Frameworks.fromRadioId(frameworkGroup.getCheckedRadioButtonId()));

        // We don't wait for the server: Firestore updates the list on the phone right away.
        if (projectId == null) {
            FirestorePaths.projects()
                    .add(project)
                    .addOnFailureListener(e -> Log.e("Firestore", "Saving the project failed", e));
        } else {
            // .set() replaces the whole document, so copy "done" back in or it would reset.
            project.setDone(done);
            FirestorePaths.projects()
                    .document(projectId)
                    .set(project)
                    .addOnFailureListener(e -> Log.e("Firestore", "Updating the project failed", e));
        }
        finish(); // close the form and go back to the list
    }
}
