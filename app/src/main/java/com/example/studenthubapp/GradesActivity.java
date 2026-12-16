package com.example.studenthubapp;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * All the student's grades, read live from Firestore, with the weighted average on top
 * and a "What do I need?" calculator.
 */
public class GradesActivity extends AppCompatActivity implements GradeAdapter.Listener {

    private static final String TAG = "Firestore";

    private GradeAdapter adapter;
    private ListenerRegistration registration;

    private TextView averageText;
    private TextView totalWeightText;
    private TextView subjectsText;
    private TextView emptyText;

    // The overall average of the grades on the screen now. The calculator dialog reads it.
    private GradeCalculator overall = new GradeCalculator();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_grades);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        averageText = findViewById(R.id.gradeAverageText);
        totalWeightText = findViewById(R.id.gradeTotalWeightText);
        subjectsText = findViewById(R.id.gradeSubjectsText);
        emptyText = findViewById(R.id.gradeEmptyText);

        adapter = new GradeAdapter(this);
        RecyclerView recyclerView = findViewById(R.id.gradeRecyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        findViewById(R.id.addGradeButton).setOnClickListener(v ->
                startActivity(new Intent(this, AddGradeActivity.class)));
        findViewById(R.id.gradeTargetButton).setOnClickListener(v -> showTargetDialog());

        showAverages(new ArrayList<>()); // show "no grades" until the data arrives
    }

    // Start listening when the screen becomes visible.
    @Override
    protected void onStart() {
        super.onStart();
        if (!FirestorePaths.isSignedIn()) {
            finish(); // every screen needs a signed-in user; MainActivity signs in first
            return;
        }
        registration = FirestorePaths.grades()
                .orderBy("date", Query.Direction.DESCENDING) // newest grade first
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        Log.e(TAG, "Loading grades failed", error);
                        Toast.makeText(this, R.string.grade_load_failed, Toast.LENGTH_LONG).show();
                        return;
                    }
                    // Runs once at the start, then again after every change.
                    List<GradeEntry> grades;
                    try {
                        grades = snapshot.toObjects(GradeEntry.class);
                    } catch (RuntimeException e) {
                        // One document with a wrong field type must not crash the app.
                        Log.e(TAG, "A grade document has a wrong field", e);
                        Toast.makeText(this, R.string.grade_load_failed, Toast.LENGTH_LONG).show();
                        return;
                    }
                    adapter.setGrades(grades);
                    emptyText.setVisibility(grades.isEmpty() ? View.VISIBLE : View.GONE);
                    showAverages(grades);
                });
    }

    // Stop listening when the screen is hidden.
    @Override
    protected void onStop() {
        super.onStop();
        if (registration != null) {
            registration.remove();
            registration = null;
        }
    }

    /**
     * Groups the grades by subject: one GradeCalculator per subject.
     * A TreeMap keeps its keys sorted, so the subjects come out in alphabetical order.
     * Static, so other screens (for example a home screen summary) can use it too.
     */
    public static Map<String, GradeCalculator> averagesBySubject(List<GradeEntry> grades) {
        Map<String, GradeCalculator> bySubject = new TreeMap<>();
        for (GradeEntry grade : grades) {
            String subject = grade.getSubject() == null ? "" : grade.getSubject().trim();
            GradeCalculator calculator = bySubject.get(subject);
            if (calculator == null) { // first grade in this subject
                calculator = new GradeCalculator();
                bySubject.put(subject, calculator);
            }
            calculator.add(grade.getScore(), grade.getWeight());
        }
        return bySubject;
    }

    /** The weighted average of all the grades together. Static for the same reason as above. */
    public static GradeCalculator overallAverage(List<GradeEntry> grades) {
        GradeCalculator calculator = new GradeCalculator();
        for (GradeEntry grade : grades) {
            calculator.add(grade.getScore(), grade.getWeight());
        }
        return calculator;
    }

    /** Fills the card on top: the big average, the total weight and one average per subject. */
    private void showAverages(List<GradeEntry> grades) {
        overall = overallAverage(grades);
        if (overall.isEmpty()) {
            averageText.setText(R.string.grade_no_average);
            totalWeightText.setText(R.string.grade_add_to_see_average);
            subjectsText.setVisibility(View.GONE);
            return;
        }
        averageText.setText(GradeCalculator.oneDecimal(overall.getAverage()));
        totalWeightText.setText(getString(R.string.grade_total_weight,
                GradeCalculator.formatNumber(overall.getTotalWeight())));

        // Builds "Math 91.2 · English 88.0 · ..." one subject at a time.
        StringBuilder text = new StringBuilder();
        for (Map.Entry<String, GradeCalculator> entry : averagesBySubject(grades).entrySet()) {
            if (entry.getValue().isEmpty()) {
                continue; // only grades with weight 0, so there is no average to show
            }
            if (text.length() > 0) {
                text.append(" · ");
            }
            text.append(entry.getKey())
                    .append(' ')
                    .append(GradeCalculator.oneDecimal(entry.getValue().getAverage()));
        }
        subjectsText.setText(text.toString());
        subjectsText.setVisibility(View.VISIBLE);
    }

    /** The "What do I need?" dialog. Its layout is dialog_grade_target.xml. */
    private void showTargetDialog() {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_grade_target, null);
        TextView currentText = dialogView.findViewById(R.id.gradeDialogCurrentText);
        EditText targetInput = dialogView.findViewById(R.id.gradeDialogTargetInput);
        EditText weightInput = dialogView.findViewById(R.id.gradeDialogWeightInput);
        TextView resultText = dialogView.findViewById(R.id.gradeDialogResultText);

        if (overall.isEmpty()) {
            currentText.setText(R.string.grade_dialog_no_grades);
        } else {
            currentText.setText(getString(R.string.grade_dialog_current,
                    GradeCalculator.oneDecimal(overall.getAverage()),
                    GradeCalculator.formatNumber(overall.getTotalWeight())));
        }

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.grade_what_do_i_need)
                .setView(dialogView)
                .setPositiveButton(R.string.grade_calculate, null) // its click is set below
                .setNegativeButton(R.string.grade_close, null)
                .show();

        // A button given to the Builder always closes the dialog. We want the dialog to stay
        // open and show the answer, so we set the click listener ourselves after show().
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v ->
                calculateNeeded(targetInput, weightInput, resultText));
    }

    /** Reads the two fields, checks them and writes the answer in resultText. */
    private void calculateNeeded(EditText targetInput, EditText weightInput, TextView resultText) {
        double target;
        try {
            target = Double.parseDouble(targetInput.getText().toString().trim());
        } catch (NumberFormatException e) {
            targetInput.setError(getString(R.string.grade_score_invalid));
            return;
        }
        if (target < 0 || target > 100) {
            targetInput.setError(getString(R.string.grade_score_invalid));
            return;
        }

        double nextWeight;
        try {
            nextWeight = Double.parseDouble(weightInput.getText().toString().trim());
        } catch (NumberFormatException e) {
            weightInput.setError(getString(R.string.grade_weight_invalid));
            return;
        }
        if (nextWeight <= 0) {
            weightInput.setError(getString(R.string.grade_weight_invalid));
            return;
        }

        double needed = GradeCalculator.scoreNeeded(
                overall.getAverage(), overall.getTotalWeight(), target, nextWeight);
        String targetText = GradeCalculator.formatNumber(target);
        String weightText = GradeCalculator.formatNumber(nextWeight);

        if (needed > 100) {
            resultText.setText(getString(R.string.grade_needed_impossible,
                    GradeCalculator.oneDecimal(needed), targetText, weightText));
        } else if (needed <= 0) {
            resultText.setText(getString(R.string.grade_needed_already, targetText));
        } else {
            resultText.setText(getString(R.string.grade_needed_result,
                    GradeCalculator.oneDecimal(needed), weightText, targetText));
        }
        resultText.setVisibility(View.VISIBLE);
    }

    /** Tapping a row opens the same form as "Add grade", filled in, so the grade can be edited. */
    @Override
    public void onGradeClicked(GradeEntry grade) {
        Intent intent = new Intent(this, AddGradeActivity.class);
        intent.putExtra(AddGradeActivity.EXTRA_ID, grade.getId());
        intent.putExtra(AddGradeActivity.EXTRA_SUBJECT, grade.getSubject());
        intent.putExtra(AddGradeActivity.EXTRA_SCORE, grade.getScore());
        intent.putExtra(AddGradeActivity.EXTRA_WEIGHT, grade.getWeight());
        intent.putExtra(AddGradeActivity.EXTRA_FRAMEWORK, grade.getFramework());
        intent.putExtra(AddGradeActivity.EXTRA_DATE, grade.getDate());
        startActivity(intent);
    }

    @Override
    public void onDeleteClicked(GradeEntry grade) {
        String name = getString(R.string.grade_delete_name,
                grade.getSubject(), GradeCalculator.formatNumber(grade.getScore()));
        new AlertDialog.Builder(this)
                .setMessage(getString(R.string.delete_question, name))
                .setPositiveButton(R.string.delete, (dialog, which) -> delete(grade))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void delete(GradeEntry grade) {
        FirestorePaths.grades()
                .document(grade.getId())
                .delete()
                .addOnFailureListener(e -> Log.e(TAG, "Deleting the grade failed", e));
    }
}
