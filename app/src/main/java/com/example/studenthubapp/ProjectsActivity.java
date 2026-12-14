package com.example.studenthubapp;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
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

import java.util.List;

/** The list of projects, read live from Firestore. */
public class ProjectsActivity extends AppCompatActivity implements ProjectAdapter.Listener {

    private static final String TAG = "Firestore";

    private ProjectAdapter adapter;
    private ListenerRegistration registration;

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

        adapter = new ProjectAdapter(this);
        RecyclerView recyclerView = findViewById(R.id.projectRecyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        findViewById(R.id.addProjectButton).setOnClickListener(v ->
                startActivity(new Intent(this, AddProjectActivity.class)));
    }

    // Start listening when the screen becomes visible.
    @Override
    protected void onStart() {
        super.onStart();
        registration = FirestorePaths.projects()
                .orderBy("dueDate")
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        Log.e(TAG, "Loading projects failed", error);
                        Toast.makeText(this, R.string.load_failed, Toast.LENGTH_LONG).show();
                        return;
                    }
                    // Runs once at the start, then again after every change.
                    List<Project> projects = snapshot.toObjects(Project.class);
                    adapter.setProjects(projects);
                    findViewById(R.id.emptyText)
                            .setVisibility(projects.isEmpty() ? View.VISIBLE : View.GONE);
                });
    }

    // Stop listening when the screen is hidden.
    @Override
    protected void onStop() {
        super.onStop();
        registration.remove();
    }

    @Override
    public void onDoneChanged(Project project, boolean done) {
        FirestorePaths.projects()
                .document(project.getId())
                .update("done", done)
                .addOnFailureListener(e -> Log.e(TAG, "Saving the checkbox failed", e));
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
