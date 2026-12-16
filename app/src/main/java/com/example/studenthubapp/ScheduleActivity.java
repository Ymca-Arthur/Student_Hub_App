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

import com.google.android.material.tabs.TabLayout;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.Calendar;
import java.util.Collections;
import java.util.List;

/**
 * The weekly timetable: one tab per school day (Sunday to Friday), and the lessons of the chosen day,
 * read live from Firestore.
 */
public class ScheduleActivity extends AppCompatActivity implements ScheduleAdapter.Listener {

    private static final String TAG = "Firestore";
    private static final String KEY_TAB = "tab";

    private ScheduleAdapter adapter;
    private TabLayout tabLayout;
    private TextView summaryText;
    private TextView emptyText;
    private ListenerRegistration registration; // null while we are not listening
    private int selectedDay; // 1 = Sunday ... 6 = Friday

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_schedule);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        summaryText = findViewById(R.id.lessonSummaryText);
        emptyText = findViewById(R.id.lessonEmptyText);

        adapter = new ScheduleAdapter(this);
        RecyclerView recyclerView = findViewById(R.id.lessonRecyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        // Open on today's tab, or on the tab the user was on before the phone rotated.
        int startTab = ScheduleUtils.todayTab(Calendar.getInstance().get(Calendar.DAY_OF_WEEK));
        if (savedInstanceState != null) {
            startTab = savedInstanceState.getInt(KEY_TAB, startTab);
        }
        selectedDay = ScheduleUtils.tabToDay(startTab);

        // One tab for each day name in res/values/arrays_schedule.xml.
        tabLayout = findViewById(R.id.lessonTabLayout);
        String[] dayNames = getResources().getStringArray(R.array.lesson_day_short_names);
        for (int i = 0; i < dayNames.length; i++) {
            // The second argument selects the tab while adding it.
            tabLayout.addTab(tabLayout.newTab().setText(dayNames[i]), i == startTab);
        }

        // Added after the tabs, so adding them does not fire it.
        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                selectedDay = ScheduleUtils.tabToDay(tab.getPosition());
                listenToSelectedDay(); // stop listening to the old day, start on the new one
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });

        findViewById(R.id.addLessonButton).setOnClickListener(v -> {
            Intent intent = new Intent(this, AddLessonActivity.class);
            intent.putExtra(AddLessonActivity.EXTRA_DAY, selectedDay); // the form opens on this day
            startActivity(intent);
        });
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(KEY_TAB, tabLayout.getSelectedTabPosition());
    }

    // Start listening when the screen becomes visible.
    @Override
    protected void onStart() {
        super.onStart();
        listenToSelectedDay();
    }

    // Stop listening when the screen is hidden.
    @Override
    protected void onStop() {
        super.onStop();
        stopListening();
    }

    /**
     * Listens to the lessons of the selected day only.
     * We filter on one field (dayOfWeek) and do NOT add orderBy("startTime"): filtering on one field
     * and ordering by another needs a composite index in the Firebase console. The day has only a
     * few lessons, so sorting them in Java is just as fast.
     */
    private void listenToSelectedDay() {
        stopListening(); // a listener for the previous tab must not keep running
        if (!FirestorePaths.isSignedIn()) {
            finish(); // every screen needs a signed-in user; MainActivity signs in first
            return;
        }
        final int day = selectedDay;
        registration = FirestorePaths.schedule()
                .whereEqualTo("dayOfWeek", day)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null || snapshot == null) {
                        Log.e(TAG, "Loading lessons failed", error);
                        Toast.makeText(this, R.string.lesson_load_failed, Toast.LENGTH_LONG).show();
                        return;
                    }
                    List<ScheduleEntry> lessons;
                    try {
                        lessons = snapshot.toObjects(ScheduleEntry.class);
                    } catch (RuntimeException e) {
                        // One document with a wrong field type must not crash the whole screen.
                        Log.e(TAG, "A lesson document has a wrong field", e);
                        Toast.makeText(this, R.string.lesson_load_failed, Toast.LENGTH_LONG).show();
                        return;
                    }
                    showLessons(lessons, day);
                });
    }

    private void stopListening() {
        if (registration != null) {
            registration.remove();
            registration = null;
        }
    }

    private void showLessons(List<ScheduleEntry> lessons, int day) {
        // Earliest lesson first. "08:00" and "10:30" are turned into minutes (480, 630) to compare them.
        Collections.sort(lessons, (a, b) -> Integer.compare(sortKey(a), sortKey(b)));

        // Only today's tab can have a lesson happening "now".
        boolean isToday = day == Calendar.getInstance().get(Calendar.DAY_OF_WEEK);
        adapter.setLessons(lessons, isToday ? ScheduleUtils.nowHHmm() : null);

        emptyText.setVisibility(lessons.isEmpty() ? View.VISIBLE : View.GONE);
        summaryText.setVisibility(lessons.isEmpty() ? View.GONE : View.VISIBLE);
        summaryText.setText(summary(lessons));
    }

    /** A lesson's start in minutes. A broken time sorts last instead of first. */
    private static int sortKey(ScheduleEntry lesson) {
        int minutes = ScheduleUtils.toMinutes(lesson.getStartTime());
        return minutes < 0 ? Integer.MAX_VALUE : minutes;
    }

    /** "5 lessons · 4h 30m": how many lessons and how much time they take together. */
    private String summary(List<ScheduleEntry> lessons) {
        int totalMinutes = 0;
        for (ScheduleEntry lesson : lessons) {
            totalMinutes += ScheduleUtils.durationMinutes(lesson.getStartTime(), lesson.getEndTime());
        }
        // Plurals pick "1 lesson" or "5 lessons" by the number (res/values/strings_schedule.xml).
        String count = getResources().getQuantityString(R.plurals.lesson_count,
                lessons.size(), lessons.size());
        String duration = getString(R.string.lesson_duration, totalMinutes / 60, totalMinutes % 60);
        return getString(R.string.lesson_summary, count, duration);
    }

    /** Tapping a row opens the same form, filled in, to edit the lesson. */
    @Override
    public void onLessonClicked(ScheduleEntry lesson) {
        Intent intent = new Intent(this, AddLessonActivity.class);
        intent.putExtra(AddLessonActivity.EXTRA_ID, lesson.getId());
        intent.putExtra(AddLessonActivity.EXTRA_SUBJECT, lesson.getSubject());
        intent.putExtra(AddLessonActivity.EXTRA_DAY, lesson.getDayOfWeek());
        intent.putExtra(AddLessonActivity.EXTRA_START, lesson.getStartTime());
        intent.putExtra(AddLessonActivity.EXTRA_END, lesson.getEndTime());
        intent.putExtra(AddLessonActivity.EXTRA_ROOM, lesson.getRoom());
        intent.putExtra(AddLessonActivity.EXTRA_TEACHER, lesson.getTeacher());
        intent.putExtra(AddLessonActivity.EXTRA_FRAMEWORK, lesson.getFramework());
        startActivity(intent);
    }

    @Override
    public void onDeleteClicked(ScheduleEntry lesson) {
        new AlertDialog.Builder(this)
                .setMessage(getString(R.string.delete_question, lesson.getSubject()))
                .setPositiveButton(R.string.delete, (dialog, which) -> delete(lesson))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void delete(ScheduleEntry lesson) {
        FirestorePaths.schedule()
                .document(lesson.getId())
                .delete()
                .addOnFailureListener(e -> Log.e(TAG, "Deleting the lesson failed", e));
    }
}
