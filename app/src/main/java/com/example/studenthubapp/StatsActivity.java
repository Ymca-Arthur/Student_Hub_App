package com.example.studenthubapp;

import android.content.Context;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Study statistics from the 25-5 timer: total this week, the streak, how many blocks,
 * a 7-day bar chart and the time per subject.
 *
 * This screen only reads the data and shows it. All the maths is in StatsCalculator,
 * which is plain Java and can be tested without a phone.
 */
public class StatsActivity extends AppCompatActivity {

    private static final String TAG = "Firestore";

    /** The chart shows this many days: today and the 6 days before it. */
    private static final int DAYS_IN_CHART = 7;

    /**
     * How far back we read. The week numbers only need 7 days, but the streak can be longer
     * than a week, so we read 60 days and filter the week in Java. 60 days of 25-minute blocks
     * is still a small amount of data.
     */
    private static final int DAYS_TO_READ = 60;

    /** The tallest bar, in dp. The day with the most minutes gets this height. */
    private static final int MAX_BAR_HEIGHT_DP = 110;

    // The ids of the 7 columns of the chart, oldest day first. An array lets us use a loop.
    private static final int[] BAR_IDS = {R.id.timerBar0, R.id.timerBar1, R.id.timerBar2,
            R.id.timerBar3, R.id.timerBar4, R.id.timerBar5, R.id.timerBar6};
    private static final int[] BAR_VALUE_IDS = {R.id.timerBarValue0, R.id.timerBarValue1,
            R.id.timerBarValue2, R.id.timerBarValue3, R.id.timerBarValue4, R.id.timerBarValue5,
            R.id.timerBarValue6};
    private static final int[] BAR_DAY_IDS = {R.id.timerBarDay0, R.id.timerBarDay1,
            R.id.timerBarDay2, R.id.timerBarDay3, R.id.timerBarDay4, R.id.timerBarDay5,
            R.id.timerBarDay6};

    private SubjectStatAdapter adapter;
    private ListenerRegistration registration;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_stats);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        adapter = new SubjectStatAdapter();
        RecyclerView recyclerView = findViewById(R.id.timerStatsRecyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);
    }

    /*
     * A snapshot listener, not a one-time get(): the numbers update by themselves if a block is
     * saved while this screen is open (for example a block that was saved offline gets uploaded),
     * and it works the same way as every other list in the app (start in onStart, stop in onStop).
     */
    @Override
    protected void onStart() {
        super.onStart();
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            showStats(new ArrayList<>()); // not signed in yet: show the empty screen
            return;
        }
        String firstDay = DateUtils.addDays(DateUtils.today(), -(DAYS_TO_READ - 1));
        // Dates are "yyyy-MM-dd" text, which sorts like the dates themselves,
        // so ">= firstDay" means "on or after that day". One field only, so no index is needed.
        registration = FirestorePaths.studySessions()
                .whereGreaterThanOrEqualTo("date", firstDay)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        Log.e(TAG, "Loading study sessions failed", error);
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
                    showStats(sessions);
                });
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (registration != null) {
            registration.remove();
            registration = null;
        }
    }

    /** Works out every number from the sessions and puts it on the screen. */
    private void showStats(List<StudySession> sessions) {
        String today = DateUtils.today();
        String weekStart = DateUtils.addDays(today, -(DAYS_IN_CHART - 1));

        // Turn the Firestore objects into the simple Entry objects the calculator works on.
        // datesWithStudy covers all 60 days (for the streak); weekEntries only the last 7 days.
        List<StatsCalculator.Entry> weekEntries = new ArrayList<>();
        Set<String> datesWithStudy = new HashSet<>();
        for (StudySession session : sessions) {
            if (session.getDate() == null) {
                continue; // broken document: skip it
            }
            datesWithStudy.add(session.getDate());
            // compareTo on "yyyy-MM-dd" text: >= 0 means the same day or later.
            if (session.getDate().compareTo(weekStart) >= 0) {
                weekEntries.add(new StatsCalculator.Entry(
                        session.getSubject(), session.getDate(), session.getMinutes()));
            }
        }

        // The three numbers at the top.
        TextView weekText = findViewById(R.id.timerStatsWeekText);
        weekText.setText(getString(R.string.timer_stats_week_total,
                formatDuration(this, StatsCalculator.totalMinutes(weekEntries))));

        int streak = StatsCalculator.streakDays(datesWithStudy, today);
        TextView streakText = findViewById(R.id.timerStatsStreakText);
        if (streak == 0) {
            streakText.setText(R.string.timer_stats_no_streak);
        } else {
            streakText.setText(getString(R.string.timer_stats_streak, streak));
        }

        TextView sessionsText = findViewById(R.id.timerStatsSessionsText);
        sessionsText.setText(getString(R.string.timer_stats_sessions, weekEntries.size()));

        findViewById(R.id.timerStatsEmptyText)
                .setVisibility(weekEntries.isEmpty() ? View.VISIBLE : View.GONE);

        showChart(StatsCalculator.minutesPerDay(weekEntries, today, DAYS_IN_CHART), today);

        // The per-subject list. minutesPerSubject already returns the biggest subject first.
        List<SubjectStat> subjectStats = new ArrayList<>();
        Map<String, Integer> perSubject = StatsCalculator.minutesPerSubject(weekEntries);
        for (Map.Entry<String, Integer> pair : perSubject.entrySet()) {
            subjectStats.add(new SubjectStat(pair.getKey(), pair.getValue()));
        }
        adapter.setStats(subjectStats);
    }

    /** Sets the height of each of the 7 bars, in proportion to that day's minutes. */
    private void showChart(int[] minutesPerDay, String today) {
        // The biggest day decides the scale. At least 1, so we never divide by 0.
        int biggest = 1;
        for (int minutes : minutesPerDay) {
            biggest = Math.max(biggest, minutes);
        }

        // dp -> pixels: screens have different densities, and LayoutParams.height is in pixels.
        float density = getResources().getDisplayMetrics().density;
        int maxHeightPx = (int) (MAX_BAR_HEIGHT_DP * density);

        String[] dayLetters = getResources().getStringArray(R.array.timer_day_letters);

        for (int i = 0; i < DAYS_IN_CHART; i++) {
            int minutes = minutesPerDay[i];

            View bar = findViewById(BAR_IDS[i]);
            ViewGroup.LayoutParams params = bar.getLayoutParams();
            params.height = maxHeightPx * minutes / biggest;
            bar.setLayoutParams(params); // tells the bar to measure itself again

            TextView valueText = findViewById(BAR_VALUE_IDS[i]);
            valueText.setText(minutes > 0 ? String.valueOf(minutes) : "");

            // Index 0 is 6 days ago, index 6 is today.
            String date = DateUtils.addDays(today, i - (DAYS_IN_CHART - 1));
            int dayOfWeek = DateUtils.dayOfWeek(date); // 1 = Sunday ... 7 = Saturday
            TextView dayText = findViewById(BAR_DAY_IDS[i]);
            dayText.setText(dayOfWeek >= 1 ? dayLetters[dayOfWeek - 1] : "");
        }
    }

    /**
     * Minutes as text the user reads: 125 -> "2h 05m", 40 -> "40m".
     * Public and static so other screens (and SubjectStatAdapter) can use the same format.
     */
    public static String formatDuration(Context context, int minutes) {
        int hours = minutes / 60;
        int rest = minutes % 60;
        if (hours == 0) {
            return context.getString(R.string.timer_minutes_only, rest);
        }
        return context.getString(R.string.timer_hours_minutes, hours, rest);
    }
}
