package com.example.studenthubapp;

import android.os.Bundle;
import android.util.Log;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

/**
 * The account screen. The app starts every student as an anonymous "guest" (MainActivity), so the
 * data belongs to a user id that lives only in this installation: uninstall the app and it is gone.
 * Here the student can protect it by adding an email and password to that same user.
 *
 * Needs Email/Password turned on in the Firebase console: Authentication → Sign-in method.
 */
public class AccountActivity extends AppCompatActivity {

    private static final String TAG = "Auth";
    private static final int MIN_PASSWORD_LENGTH = 6; // Firebase refuses shorter passwords

    private FirebaseAuth auth;
    private TextView statusText;
    private TextView errorText;
    private EditText emailInput;
    private EditText passwordInput;
    private Button createButton;
    private Button signInButton;
    private Button forgotButton;
    private Button signOutButton;

    // Called by Firebase whenever someone signs in or out, so the screen always shows the truth.
    private final FirebaseAuth.AuthStateListener authStateListener =
            firebaseAuth -> showUser(firebaseAuth.getCurrentUser());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_account);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        auth = FirebaseAuth.getInstance();
        statusText = findViewById(R.id.accountStatusText);
        errorText = findViewById(R.id.accountErrorText);
        emailInput = findViewById(R.id.accountEmailInput);
        passwordInput = findViewById(R.id.accountPasswordInput);
        createButton = findViewById(R.id.accountCreateButton);
        signInButton = findViewById(R.id.accountSignInButton);
        forgotButton = findViewById(R.id.accountForgotButton);
        signOutButton = findViewById(R.id.accountSignOutButton);

        createButton.setOnClickListener(v -> createAccount());
        signInButton.setOnClickListener(v -> confirmSignIn());
        forgotButton.setOnClickListener(v -> sendResetEmail());
        signOutButton.setOnClickListener(v -> confirmSignOut());
    }

    @Override
    protected void onStart() {
        super.onStart();
        auth.addAuthStateListener(authStateListener); // also calls it once straight away
    }

    @Override
    protected void onStop() {
        super.onStop();
        auth.removeAuthStateListener(authStateListener);
    }

    /** Shows who is signed in, and only the buttons that make sense for that. */
    private void showUser(FirebaseUser user) {
        if (user == null) {
            // Only for a moment, between signing out and the new guest account.
            statusText.setText(R.string.account_status_connecting);
            createButton.setVisibility(View.GONE);
            return;
        }
        if (user.isAnonymous()) {
            statusText.setText(R.string.account_status_guest);
            createButton.setVisibility(View.VISIBLE);
        } else {
            statusText.setText(getString(R.string.account_status_signed_in, user.getEmail()));
            createButton.setVisibility(View.GONE); // this user already has an email
        }
    }

    // ---------- Create account ----------

    private void createAccount() {
        String email = readEmail();
        String password = readPassword();
        if (email == null || password == null) {
            return;
        }
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) {
            showErrorText(getString(R.string.not_signed_in));
            return;
        }
        // Why "link" and not createUserWithEmailAndPassword?
        // createUser... would make a brand-new user with a NEW user id, and all the data is saved
        // under users/{old id}, so the student would start with an empty app.
        // linkWithCredential adds the email and password to the user we already have, so the user
        // id stays the same and every project, exam and grade stays where it is.
        AuthCredential credential = EmailAuthProvider.getCredential(email, password);
        setBusy(true);
        user.linkWithCredential(credential)
                .addOnSuccessListener(result -> {
                    Toast.makeText(this, R.string.account_created, Toast.LENGTH_LONG).show();
                    passwordInput.setText("");
                    // Linking does not count as signing in or out, so the AuthStateListener is
                    // not called. Update the screen ourselves.
                    showUser(auth.getCurrentUser());
                })
                .addOnFailureListener(this::showError)
                .addOnCompleteListener(task -> setBusy(false));
    }

    // ---------- Sign in ----------

    private void confirmSignIn() {
        String email = readEmail();
        String password = readPassword();
        if (email == null || password == null) {
            return;
        }
        FirebaseUser user = auth.getCurrentUser();
        if (user != null && user.isAnonymous()) {
            // Signing in switches to the other account's user id, and the guest's data stays
            // behind under the old id. Make sure the student knows before it happens.
            new AlertDialog.Builder(this)
                    .setTitle(R.string.account_sign_in)
                    .setMessage(R.string.account_sign_in_warning)
                    .setPositiveButton(R.string.account_sign_in, (dialog, which) ->
                            signIn(email, password))
                    .setNegativeButton(R.string.cancel, null)
                    .show();
        } else {
            signIn(email, password);
        }
    }

    private void signIn(String email, String password) {
        setBusy(true);
        auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> {
                    passwordInput.setText("");
                    Toast.makeText(this, R.string.account_signed_in, Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(this::showError)
                .addOnCompleteListener(task -> setBusy(false));
    }

    // ---------- Forgot password ----------

    private void sendResetEmail() {
        String email = readEmail(); // only the email is needed here
        if (email == null) {
            return;
        }
        setBusy(true);
        auth.sendPasswordResetEmail(email)
                .addOnSuccessListener(unused -> Toast.makeText(this,
                        getString(R.string.account_reset_sent, email), Toast.LENGTH_LONG).show())
                .addOnFailureListener(this::showError)
                .addOnCompleteListener(task -> setBusy(false));
    }

    // ---------- Sign out ----------

    private void confirmSignOut() {
        FirebaseUser user = auth.getCurrentUser();
        boolean guest = user == null || user.isAnonymous();
        new AlertDialog.Builder(this)
                .setTitle(R.string.account_sign_out)
                // A guest has no email and password to come back with, so for them it is goodbye.
                .setMessage(guest ? R.string.account_sign_out_guest_warning
                        : R.string.account_sign_out_question)
                .setPositiveButton(R.string.account_sign_out, (dialog, which) -> signOut())
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void signOut() {
        auth.signOut();
        // Every screen needs a signed-in user (FirestorePaths uses its id), so straight away
        // continue as a new, empty guest - the same thing MainActivity does on first launch.
        setBusy(true);
        auth.signInAnonymously()
                .addOnFailureListener(this::showError)
                .addOnCompleteListener(task -> setBusy(false));
    }

    // ---------- Small helpers ----------

    /** The email from the form, or null (with an error on the field) if it is not an email. */
    private String readEmail() {
        String email = emailInput.getText().toString().trim();
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            emailInput.setError(getString(R.string.account_email_invalid));
            return null;
        }
        return email;
    }

    /** The password from the form, or null (with an error on the field) if it is too short. */
    private String readPassword() {
        String password = passwordInput.getText().toString();
        if (password.length() < MIN_PASSWORD_LENGTH) {
            passwordInput.setError(getString(R.string.account_password_short, MIN_PASSWORD_LENGTH));
            return null;
        }
        return password;
    }

    /** Firebase explains what went wrong in e.getMessage() (wrong password, email taken...). */
    private void showError(Exception e) {
        Log.e(TAG, "Account action failed", e);
        showErrorText(e.getMessage());
    }

    private void showErrorText(String message) {
        errorText.setText(message);
        errorText.setVisibility(View.VISIBLE);
    }

    /** Greys the buttons out while Firebase is working, so one tap can't run twice. */
    private void setBusy(boolean busy) {
        if (busy) {
            errorText.setVisibility(View.GONE); // a new try: hide the old error
        }
        createButton.setEnabled(!busy);
        signInButton.setEnabled(!busy);
        forgotButton.setEnabled(!busy);
        signOutButton.setEnabled(!busy);
    }
}
