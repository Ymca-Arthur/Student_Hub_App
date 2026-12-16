package com.example.studenthubapp;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.List;

/** The list of projects, read live from Firestore, with an All / Open / Done filter. */
public class ProjectsActivity extends AppCompatActivity implements ProjectAdapter.Listener {

    private static final String TAG = "Firestore";

    // Which filter button is pressed. Saved as text so it survives rotating the phone.
    private static final String KEY_FILTER = "filter";
    private static final String FILTER_ALL = "all";
    private static final String FILTER_OPEN = "open";
    private static final String FILTER_DONE = "done";

    private ProjectAdapter adapter;
    private ListenerRegistration registration;
    private TextView summaryText;
    private TextView emptyText;

    // Every project from Firestore. The filter picks from this list, so changing the filter
    // does not need to ask Firestore again.
    private final List<Project> allProjects = new ArrayList<>();
    private String filter = FILTER_ALL;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_projects);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        summaryText = findViewById(R.id.projectSummaryText);
        emptyText = findViewById(R.id.emptyText);

        adapter = new ProjectAdapter(this);
        RecyclerView recyclerView = findViewById(R.id.projectRecyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        // After a rotation, bring back the filter the student had chosen.
        if (savedInstanceState != null) {
            filter = savedInstanceState.getString(KEY_FILTER, FILTER_ALL);
        }
        MaterialButtonToggleGroup filterGroup = findViewById(R.id.projectFilterGroup);
        filterGroup.check(buttonIdFor(filter));
        // isChecked is false for the button that was just let go, so we only react to the new one.
        filterGroup.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) {
                filter = filterFor(checkedId);
                showProjects();
            }
        });

        findViewById(R.id.addProjectButton).setOnClickListener(v ->
                startActivity(new Intent(this, AddProjectActivity.class)));
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(KEY_FILTER, filter);
    }

    // Start listening when the screen becomes visible.
    @Override
    protected void onStart() {
        super.onStart();
        if (!FirestorePaths.isSignedIn()) {
            finish(); // every screen needs a signed-in user; MainActivity signs in first
            return;
        }
        registration = FirestorePaths.projects()
                .orderBy("dueDate")
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        Log.e(TAG, "Loading projects failed", error);
                        Toast.makeText(this, R.string.load_failed, Toast.LENGTH_LONG).show();
                        return;
                    }
                    // Runs once at the start, then again after every change.
                    List<Project> projects;
                    try {
                        projects = snapshot.toObjects(Project.class);
                    } catch (RuntimeException e) {
                        // One document with a wrong field type (for example "done" saved as text
                        // in the console) would otherwise crash the whole screen.
                        Log.e(TAG, "A project document has a wrong field type", e);
                        Toast.makeText(this, R.string.load_failed, Toast.LENGTH_LONG).show();
                        return;
                    }
                    allProjects.clear();
                    allProjects.addAll(projects);
                    showProjects();
                });
    }

    // Stop listening when the screen is hidden.
    @Override
    protected void onStop() {
        super.onStop();
        if (registration != null) { // null if onStart returned early
            registration.remove();
            registration = null;
        }
    }

    /** Applies the filter to allProjects, shows the result and updates the summary line. */
    private void showProjects() {
        List<Project> shown = new ArrayList<>();
        int openCount = 0;
        int overdueCount = 0;
        for (Project project : allProjects) {
            if (!project.isDone()) {
                openCount++;
                if (DateUtils.daysUntil(project.getDueDate()) < 0) {
                    overdueCount++;
                }
            }
            if (FILTER_ALL.equals(filter)
                    || (FILTER_OPEN.equals(filter) && !project.isDone())
                    || (FILTER_DONE.equals(filter) && project.isDone())) {
                shown.add(project);
            }
        }
        adapter.setProjects(shown);

        summaryText.setText(getString(R.string.project_summary, openCount, overdueCount));
        summaryText.setVisibility(allProjects.isEmpty() ? View.GONE : View.VISIBLE);

        // Two different "empty" messages: no projects at all, or none that match the filter.
        emptyText.setText(allProjects.isEmpty() ? R.string.no_projects : R.string.project_filter_empty);
        emptyText.setVisibility(shown.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private static String filterFor(int buttonId) {
        if (buttonId == R.id.projectFilterOpen) {
            return FILTER_OPEN;
        }
        if (buttonId == R.id.projectFilterDone) {
            return FILTER_DONE;
        }
        return FILTER_ALL;
    }

    private static int buttonIdFor(String filter) {
        if (FILTER_OPEN.equals(filter)) {
            return R.id.projectFilterOpen;
        }
        if (FILTER_DONE.equals(filter)) {
            return R.id.projectFilterDone;
        }
        return R.id.projectFilterAll;
    }

    @Override
    public void onDoneChanged(Project project, boolean done) {
        FirestorePaths.projects()
                .document(project.getId())
                .update("done", done)
                .addOnFailureListener(e -> Log.e(TAG, "Saving the checkbox failed", e));
    }

    /** Opens the same form we use for adding, but filled in, so it works as "Edit". */
    @Override
    public void onProjectClicked(Project project) {
        Intent intent = new Intent(this, AddProjectActivity.class);
        intent.putExtra(AddProjectActivity.EXTRA_ID, project.getId());
        intent.putExtra(AddProjectActivity.EXTRA_TITLE, project.getTitle());
        intent.putExtra(AddProjectActivity.EXTRA_DUE_DATE, project.getDueDate());
        intent.putExtra(AddProjectActivity.EXTRA_FRAMEWORK, project.getFramework());
        intent.putExtra(AddProjectActivity.EXTRA_DONE, project.isDone());
        startActivity(intent);
    }

    @Override
    public void onDeleteClicked(Project project) {
        new AlertDialog.Builder(this)
                .setMessage(getString(R.string.delete_question, project.getTitle()))
                .setPositiveButton(R.string.delete, (dialog, which) -> delete(project))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void delete(Project project) {
        FirestorePaths.projects()
                .document(project.getId())
                .delete()
                .addOnFailureListener(e -> Log.e(TAG, "Deleting failed", e));
    }
}
