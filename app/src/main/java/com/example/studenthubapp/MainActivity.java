package com.example.studenthubapp;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.auth.FirebaseAuth;

/** Home screen: one square per feature. */
public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        signIn();

        findViewById(R.id.projectsButton).setOnClickListener(v -> openProjects());

        // These four screens are not built yet.
        findViewById(R.id.scheduleButton).setOnClickListener(v -> showComingSoon());
        findViewById(R.id.examsButton).setOnClickListener(v -> showComingSoon());
        findViewById(R.id.gradesButton).setOnClickListener(v -> showComingSoon());
        findViewById(R.id.pomodoroButton).setOnClickListener(v -> showComingSoon());
    }

    // Anonymous sign-in: the user gets an id without typing anything.
    // Firebase remembers it, so this only needs the internet the first time.
    private void signIn() {
        FirebaseAuth auth = FirebaseAuth.getInstance();
        if (auth.getCurrentUser() == null) {
            auth.signInAnonymously()
                    .addOnFailureListener(e -> Log.e("Auth", "Sign-in failed", e));
        }
    }

    private void openProjects() {
        // Projects are stored under the user's id, so we can't open the screen without one.
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            Toast.makeText(this, R.string.not_signed_in, Toast.LENGTH_SHORT).show();
            signIn(); // try again
            return;
        }
        startActivity(new Intent(this, ProjectsActivity.class));
    }

    private void showComingSoon() {
        Toast.makeText(this, R.string.coming_soon, Toast.LENGTH_SHORT).show();
    }
}
