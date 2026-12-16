package com.example.studenthubapp;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.util.Log;
import android.view.WindowManager;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.List;
import java.util.Locale;

/**
 * The 25-5 (Pomodoro) timer: 25 minutes of focus, then a 5-minute break.
 * After every 4th focus block the break is a long one (3 times the short break).
 * Each finished focus block is saved to Firestore as a StudySession, for the statistics screen.
 *
 * How the timer works, in one sentence: we remember WHEN the phase ends (endTime, a clock time
 * in milliseconds), and a CountDownTimer wakes us up every second to redraw "mm:ss".
 * Saving the end time (and not "how many seconds are left") keeps the timer right after the
 * screen is rotated, because the clock keeps going while Android rebuilds the screen.
 *
 * Limitation (on purpose, to keep it simple): the CountDownTimer lives inside this screen.
 * If the user leaves the screen with Back, the timer stops. A timer that survives that needs a
 * "foreground Service", which is more than this project needs.
 */
public class PomodoroActivity extends AppCompatActivity {

    private static final String TAG = "Timer";

    // The three phases. Plain numbers are enough here; they are only used inside this screen.
    private static final int PHASE_FOCUS = 0;
    private static final int PHASE_SHORT_BREAK = 1;
    private static final int PHASE_LONG_BREAK = 2;

    /** After this many focus blocks the break is a long one. */
    private static final int BLOCKS_PER_ROUND = 4;

    private static final int NOTIFICATION_ID = 2001;

    // SharedPreferences: a small key-value file on the phone for settings that must survive
    // closing the app (the last subject and the 25-5 / 50-10 choice).
    private static final String PREFS_NAME = "timer_prefs";
    private static final String PREF_LAST_SUBJECT = "last_subject";
    private static final String PREF_FOCUS_MINUTES = "focus_minutes";

    // Keys for onSaveInstanceState (the Bundle Android keeps while it rebuilds the screen).
    private static final String KEY_PHASE = "phase";
    private static final String KEY_RUNNING = "running";
    private static final String KEY_END_TIME = "end_time";
    private static final String KEY_REMAINING = "remaining";
    private static final String KEY_COMPLETED = "completed_blocks";
    private static final String KEY_FOCUS_STARTED_AT = "focus_started_at";

    // Lengths in minutes. 25-5 by default; 50-10 if the user picked it.
    private int focusMinutes = 25;
    private int breakMinutes = 5;

    // The state of the timer. Everything the screen shows is worked out from these fields.
    private int phase = PHASE_FOCUS;
    private boolean running = false;
    private long endTime;          // clock time (ms) when the phase ends; used while running
    private long remainingMillis;  // time left in the phase; used while paused
    private int completedBlocks = 0; // focus blocks done since the screen opened
    private long focusStartedAt = 0; // clock time the current focus block started (0 = not started)

    private CountDownTimer countDownTimer;
    private ListenerRegistration todayRegistration;
    private SharedPreferences prefs;

    private AutoCompleteTextView subjectInput;
    private RadioButton mode25Radio;
    private RadioButton mode50Radio;
    private TextView phaseText;
    private TextView blockText;
    private TextView timeText;
    private TextView todayText;
    private CircularProgressIndicator progress;
    private Button startPauseButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_pomodoro);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        subjectInput = findViewById(R.id.timerSubjectInput);
        mode25Radio = findViewById(R.id.timerMode25Radio);
        mode50Radio = findViewById(R.id.timerMode50Radio);
        phaseText = findViewById(R.id.timerPhaseText);
        blockText = findViewById(R.id.timerBlockText);
        timeText = findViewById(R.id.timerTimeText);
        todayText = findViewById(R.id.timerTodayText);
        progress = findViewById(R.id.timerProgress);
        startPauseButton = findViewById(R.id.timerStartPauseButton);

        // Settings saved last time.
        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        focusMinutes = prefs.getInt(PREF_FOCUS_MINUTES, 25);
        breakMinutes = focusMinutes / 5; // 25 -> 5, 50 -> 10
        RadioGroup modeGroup = findViewById(R.id.timerModeGroup);
        modeGroup.check(focusMinutes == 50 ? R.id.timerMode50Radio : R.id.timerMode25Radio);
        // The listener is set AFTER check(), so restoring the saved choice does not call it.
        modeGroup.setOnCheckedChangeListener((group, checkedId) -> onModeChanged(checkedId));

        Subjects.attachSuggestions(this, subjectInput);
        // false = do not open the suggestion list just because we filled the field in.
        subjectInput.setText(prefs.getString(PREF_LAST_SUBJECT, ""), false);

        startPauseButton.setOnClickListener(v -> {
            if (running) {
                pause();
            } else {
                startPhase();
            }
        });
        findViewById(R.id.timerResetButton).setOnClickListener(v -> resetPhase());
        findViewById(R.id.timerSkipButton).setOnClickListener(v -> nextPhase());
        findViewById(R.id.timerStatsButton).setOnClickListener(v ->
                startActivity(new Intent(this, StatsActivity.class)));

        if (savedInstanceState == null) {
            // A fresh screen: a full focus block, waiting for Start.
            remainingMillis = phaseLengthMillis(phase);
        } else {
            // The screen was rebuilt (for example the phone was rotated): take back the state.
            phase = savedInstanceState.getInt(KEY_PHASE);
            running = savedInstanceState.getBoolean(KEY_RUNNING);
            endTime = savedInstanceState.getLong(KEY_END_TIME);
            remainingMillis = savedInstanceState.getLong(KEY_REMAINING);
            completedBlocks = savedInstanceState.getInt(KEY_COMPLETED);
            focusStartedAt = savedInstanceState.getLong(KEY_FOCUS_STARTED_AT);
        }

        if (running) {
            // The clock kept going while the screen was rebuilt, so work out the time left again.
            remainingMillis = endTime - System.currentTimeMillis();
            if (remainingMillis <= 0) {
                remainingMillis = 0;
                onPhaseFinished(); // it ended while the screen was gone
            } else {
                startCountDown();
            }
        }
        updateUi();

        // Only the first time the screen opens, not after every rotation.
        if (savedInstanceState == null) {
            askForNotificationPermission();
        }
    }

    // Show today's study minutes, live. Listening only while the screen is visible.
    @Override
    protected void onStart() {
        super.onStart();
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            return; // not signed in yet; FirestorePaths needs the user's id
        }
        todayRegistration = FirestorePaths.studySessions()
                .whereEqualTo("date", DateUtils.today())
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        Log.e(TAG, "Loading today's study time failed", error);
                        Toast.makeText(this, R.string.timer_load_failed, Toast.LENGTH_LONG).show();
                        return;
                    }
                    List<StudySession> sessions;
                    try {
                        sessions = snapshot.toObjects(StudySession.class);
                    } catch (RuntimeException e) {
                        // One document with a wrong field type must not crash the app.
                        Log.e(TAG, "A study session has a wrong field", e);
                        Toast.makeText(this, R.string.timer_load_failed, Toast.LENGTH_LONG).show();
                        return;
                    }
                    // Adding up in Java: Firestore can also sum, but a loop is easy to explain.
                    int minutes = 0;
                    for (StudySession session : sessions) {
                        minutes += session.getMinutes();
                    }
                    todayText.setText(getString(R.string.timer_today_total, minutes));
                });
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (todayRegistration != null) {
            todayRegistration.remove();
            todayRegistration = null;
        }
    }

    // Android calls this before it destroys the screen (for example on rotation).
    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(KEY_PHASE, phase);
        outState.putBoolean(KEY_RUNNING, running);
        outState.putLong(KEY_END_TIME, endTime);
        outState.putLong(KEY_REMAINING, remainingMillis);
        outState.putInt(KEY_COMPLETED, completedBlocks);
        outState.putLong(KEY_FOCUS_STARTED_AT, focusStartedAt);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Stop the ticking, or the old (destroyed) screen would keep getting onTick calls.
        cancelCountDown();
    }

    // ---------------------------------------------------------------------------------------
    // Transitions: one method for each thing that can happen to the timer.
    // ---------------------------------------------------------------------------------------

    /** Start (or continue after Pause) the current phase. */
    private void startPhase() {
        if (phase == PHASE_FOCUS && focusStartedAt == 0) {
            focusStartedAt = System.currentTimeMillis(); // a new focus block, not a resume
        }
        prefs.edit().putString(PREF_LAST_SUBJECT, subjectInput.getText().toString().trim()).apply();

        endTime = System.currentTimeMillis() + remainingMillis;
        running = true;
        startCountDown();
        updateUi();
    }

    /** Pause: remember how much time is left, and stop ticking. */
    private void pause() {
        cancelCountDown();
        remainingMillis = Math.max(0, endTime - System.currentTimeMillis());
        running = false;
        updateUi();
    }

    /** Reset: the current phase starts again from its full length (and waits for Start). */
    private void resetPhase() {
        cancelCountDown();
        running = false;
        remainingMillis = phaseLengthMillis(phase);
        if (phase == PHASE_FOCUS) {
            focusStartedAt = 0;
        }
        updateUi();
    }

    /** The time of a phase ran out. */
    private void onPhaseFinished() {
        cancelCountDown();
        running = false;
        remainingMillis = 0;
        buzz();

        if (phase == PHASE_FOCUS) {
            String subject = saveStudySession();
            NotificationHelper.show(this, NotificationHelper.CHANNEL_TIMER, NOTIFICATION_ID,
                    getString(R.string.timer_focus_done_title),
                    getString(R.string.timer_focus_done_text, subject, focusMinutes),
                    PomodoroActivity.class);
            nextPhase();
            startPhase(); // the break starts by itself
        } else {
            NotificationHelper.show(this, NotificationHelper.CHANNEL_TIMER, NOTIFICATION_ID,
                    getString(R.string.timer_break_done_title),
                    getString(R.string.timer_break_done_text),
                    PomodoroActivity.class);
            nextPhase(); // focus waits for the user to press Start
        }
    }

    /**
     * Move on to the next phase, stopped. Used when a phase ends and by the Skip button.
     * Leaving a focus block (finished or skipped) moves the block counter on. Only a finished
     * block is saved as study time (in onPhaseFinished), so skipping does not add minutes.
     */
    private void nextPhase() {
        cancelCountDown();
        running = false;
        if (phase == PHASE_FOCUS) {
            completedBlocks++;
            // Every 4th block (4, 8, 12...) earns a long break. % is the remainder of a division.
            if (completedBlocks % BLOCKS_PER_ROUND == 0) {
                phase = PHASE_LONG_BREAK;
            } else {
                phase = PHASE_SHORT_BREAK;
            }
        } else {
            phase = PHASE_FOCUS;
        }
        focusStartedAt = 0;
        remainingMillis = phaseLengthMillis(phase);
        updateUi();
    }

    /** The user picked 25-5 or 50-10. Only possible while stopped (the buttons are disabled while running). */
    private void onModeChanged(int checkedId) {
        int newFocusMinutes = (checkedId == R.id.timerMode50Radio) ? 50 : 25;
        if (running || newFocusMinutes == focusMinutes) {
            return;
        }
        focusMinutes = newFocusMinutes;
        breakMinutes = focusMinutes / 5;
        prefs.edit().putInt(PREF_FOCUS_MINUTES, focusMinutes).apply();
        // The current phase starts again with the new length.
        resetPhase();
    }

    // ---------------------------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------------------------

    /** Starts the CountDownTimer that ticks once a second until endTime. */
    private void startCountDown() {
        cancelCountDown();
        countDownTimer = new CountDownTimer(endTime - System.currentTimeMillis(), 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                remainingMillis = millisUntilFinished;
                updateUi();
            }

            @Override
            public void onFinish() {
                onPhaseFinished();
            }
        };
        countDownTimer.start();
    }

    private void cancelCountDown() {
        if (countDownTimer != null) {
            countDownTimer.cancel();
            countDownTimer = null;
        }
    }

    /** Length of a phase in milliseconds. A long break is 3 short breaks. */
    private long phaseLengthMillis(int whichPhase) {
        int minutes;
        if (whichPhase == PHASE_FOCUS) {
            minutes = focusMinutes;
        } else if (whichPhase == PHASE_SHORT_BREAK) {
            minutes = breakMinutes;
        } else {
            minutes = breakMinutes * 3;
        }
        return minutes * 60 * 1000L;
    }

    /** Saves the finished focus block to Firestore and returns the subject it was saved under. */
    private String saveStudySession() {
        String subject = subjectInput.getText().toString().trim();
        if (subject.isEmpty()) {
            subject = getString(R.string.timer_general_subject);
        }
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            Log.w(TAG, "Not signed in, so the study block was not saved");
            return subject;
        }
        // If we somehow lost the start time, work it out from the end time.
        long startedAt = focusStartedAt != 0 ? focusStartedAt : endTime - focusMinutes * 60 * 1000L;
        StudySession session = new StudySession(subject, DateUtils.today(), focusMinutes, startedAt);
        // No need to wait: Firestore puts it in the local cache at once and uploads it later.
        FirestorePaths.studySessions()
                .add(session)
                .addOnFailureListener(e -> Log.e(TAG, "Saving the study block failed", e));
        return subject;
    }

    /** A short buzz so the student notices the end of a phase without looking at the screen. */
    @SuppressWarnings("deprecation") // the old vibrate(long) is still the only way below Android 8
    private void buzz() {
        Vibrator vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        if (vibrator == null || !vibrator.hasVibrator()) {
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(500, VibrationEffect.DEFAULT_AMPLITUDE));
        } else {
            vibrator.vibrate(500);
        }
    }

    /** Android 13+ needs the user's OK before the "block done" notification can show. */
    private void askForNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
    }

    /** Redraws everything from the state fields. Called after every change. */
    private void updateUi() {
        if (phase == PHASE_FOCUS) {
            phaseText.setText(R.string.timer_phase_focus);
            // During focus: the block we are working on now.
            blockText.setText(getString(R.string.timer_block_counter,
                    completedBlocks % BLOCKS_PER_ROUND + 1, BLOCKS_PER_ROUND));
        } else {
            phaseText.setText(phase == PHASE_LONG_BREAK
                    ? R.string.timer_phase_long_break : R.string.timer_phase_short_break);
            // During a break: the block we just finished.
            blockText.setText(getString(R.string.timer_block_counter,
                    (Math.max(completedBlocks, 1) - 1) % BLOCKS_PER_ROUND + 1, BLOCKS_PER_ROUND));
        }

        // Round UP to whole seconds, so the display shows 00:01 (not 00:00) in the last second.
        long secondsLeft = (remainingMillis + 999) / 1000;
        timeText.setText(String.format(Locale.US, "%02d:%02d", secondsLeft / 60, secondsLeft % 60));
        progress.setMax((int) (phaseLengthMillis(phase) / 1000));
        progress.setProgress((int) secondsLeft); // the ring empties as time goes by

        startPauseButton.setText(running ? R.string.timer_pause : R.string.timer_start);
        mode25Radio.setEnabled(!running);
        mode50Radio.setEnabled(!running);

        // Keep the screen on while the timer runs, so the phone does not go to sleep mid-block.
        if (running) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        } else {
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }
    }
}
