package com.example.studenthubapp;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QuerySnapshot;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Home screen. The top half sums up today (next exam, classes, projects, average, study time),
 * read live from Firestore. The bottom half has one tile per feature.
 */
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "Home";

    // All the live listeners of this screen, so onStop can remove them in one loop.
    private final List<ListenerRegistration> registrations = new ArrayList<>();
    private boolean visible; // true between onStart and onStop

    private TextView examSubjectText;
    private TextView examDetailText;
    private TextView lessonText;
    private TextView lessonDetailText;
    private TextView projectsValue;
    private TextView projectsDetail;
    private TextView averageValue;
    private TextView studyValue;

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

        examSubjectText = findViewById(R.id.homeExamSubjectText);
        examDetailText = findViewById(R.id.homeExamDetailText);
        lessonText = findViewById(R.id.homeLessonText);
        lessonDetailText = findViewById(R.id.homeLessonDetailText);
        projectsValue = findViewById(R.id.homeProjectsValue);
        projectsDetail = findViewById(R.id.homeProjectsDetail);
        averageValue = findViewById(R.id.homeAverageValue);
        studyValue = findViewById(R.id.homeStudyValue);

        TextView greeting = findViewById(R.id.homeGreetingText);
        greeting.setText(greeting());
        TextView date = findViewById(R.id.homeDateText);
        date.setText(new SimpleDateFormat("EEEE, d MMMM", Locale.getDefault())
                .format(Calendar.getInstance().getTime()));

        // The 6 tiles: the same layout file, each with its own icon and text.
        setUpTile(R.id.projectsButton, R.drawable.ic_projects, R.string.projects, ProjectsActivity.class);
        setUpTile(R.id.scheduleButton, R.drawable.ic_schedule, R.string.weekly_schedule, ScheduleActivity.class);
        setUpTile(R.id.examsButton, R.drawable.ic_exams, R.string.upcoming_exams, ExamsActivity.class);
        setUpTile(R.id.gradesButton, R.drawable.ic_grades, R.string.grades, GradesActivity.class);
        setUpTile(R.id.pomodoroButton, R.drawable.ic_timer, R.string.pomodoro, PomodoroActivity.class);
        setUpTile(R.id.statsButton, R.drawable.ic_stats, R.string.home_statistics, StatsActivity.class);

        // The summary cards open the screen they sum up.
        findViewById(R.id.homeExamCard).setOnClickListener(v -> open(ExamsActivity.class));
        findViewById(R.id.homeLessonCard).setOnClickListener(v -> open(ScheduleActivity.class));
        findViewById(R.id.homeProjectsCard).setOnClickListener(v -> open(ProjectsActivity.class));
        findViewById(R.id.homeAverageCard).setOnClickListener(v -> open(GradesActivity.class));
        findViewById(R.id.homeStudyCard).setOnClickListener(v -> open(PomodoroActivity.class));
        findViewById(R.id.homeQuickAddCard).setOnClickListener(v -> open(QuickAddActivity.class));
        // The account screen works for a guest too, so it does not need the sign-in check.
        findViewById(R.id.homeAccountButton).setOnClickListener(v ->
                startActivity(new Intent(this, AccountActivity.class)));

        NotificationHelper.createChannels(this);
    }

    private void setUpTile(int tileId, int iconRes, int labelRes, Class<?> screen) {
        View tile = findViewById(tileId);
        ImageView icon = tile.findViewById(R.id.tileIcon);
        TextView label = tile.findViewById(R.id.tileLabel);
        icon.setImageResource(iconRes);
        label.setText(labelRes);
        tile.setOnClickListener(v -> open(screen));
    }

    @Override
    protected void onStart() {
        super.onStart();
        visible = true;
        if (FirestorePaths.isSignedIn()) {
            startListening();
        } else {
            // Anonymous sign-in: the user gets an id without typing anything.
            // Firebase remembers it, so this only needs the internet the first time.
            FirebaseAuth.getInstance().signInAnonymously()
                    .addOnSuccessListener(result -> {
                        // The screen may have been closed while we waited for the server.
                        if (visible) {
                            startListening();
                        }
                    })
                    .addOnFailureListener(e -> Log.e("Auth", "Sign-in failed", e));
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        visible = false;
        for (ListenerRegistration registration : registrations) {
            registration.remove();
        }
        registrations.clear();
    }

    /** Opens a feature screen. Data is stored under the user's id, so we need one first. */
    private void open(Class<?> screen) {
        if (!FirestorePaths.isSignedIn()) {
            Toast.makeText(this, R.string.not_signed_in, Toast.LENGTH_SHORT).show();
            FirebaseAuth.getInstance().signInAnonymously(); // try again
            return;
        }
        startActivity(new Intent(this, screen));
    }

    private String greeting() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (hour >= 5 && hour < 12) {
            return getString(R.string.home_good_morning);
        }
        if (hour >= 12 && hour < 17) {
            return getString(R.string.home_good_afternoon);
        }
        return getString(R.string.home_good_evening);
    }

    // ---- Live summaries. Each one is a normal Firestore query; the screen updates by itself. ----

    private void startListening() {
        String today = DateUtils.today();

        // The next exam: dates are "yyyy-MM-dd" text, so "from today on, earliest first, take 1".
        registrations.add(FirestorePaths.exams()
                .whereGreaterThanOrEqualTo("date", today)
                .orderBy("date")
                .limit(1)
                .addSnapshotListener((snapshot, error) -> {
                    List<Exam> exams = read(snapshot, error, Exam.class);
                    if (exams != null) {
                        showNextExam(exams, today);
                    }
                }));

        // Today's classes. On Saturday nothing matches, because the timetable is Sunday to Friday.
        int day = Calendar.getInstance().get(Calendar.DAY_OF_WEEK);
        registrations.add(FirestorePaths.schedule()
                .whereEqualTo("dayOfWeek", day)
                .addSnapshotListener((snapshot, error) -> {
                    List<ScheduleEntry> lessons = read(snapshot, error, ScheduleEntry.class);
                    if (lessons != null) {
                        showLessons(lessons);
                    }
                }));

        // Open projects, and how many of them are late.
        registrations.add(FirestorePaths.projects()
                .whereEqualTo("done", false)
                .addSnapshotListener((snapshot, error) -> {
                    List<Project> projects = read(snapshot, error, Project.class);
                    if (projects != null) {
                        showProjects(projects);
                    }
                }));

        // The weighted average of all grades (the same calculation as the Grades screen).
        registrations.add(FirestorePaths.grades()
                .addSnapshotListener((snapshot, error) -> {
                    List<GradeEntry> grades = read(snapshot, error, GradeEntry.class);
                    if (grades != null) {
                        GradeCalculator calculator = GradesActivity.overallAverage(grades);
                        averageValue.setText(calculator.isEmpty()
                                ? getString(R.string.home_dash)
                                : GradeCalculator.oneDecimal(calculator.getAverage()));
                    }
                }));

        // Minutes studied today with the Pomodoro timer.
        registrations.add(FirestorePaths.studySessions()
                .whereEqualTo("date", today)
                .addSnapshotListener((snapshot, error) -> {
                    List<StudySession> sessions = read(snapshot, error, StudySession.class);
                    if (sessions != null) {
                        int minutes = 0;
                        for (StudySession session : sessions) {
                            minutes += session.getMinutes();
                        }
                        studyValue.setText(getString(R.string.home_minutes, minutes));
                    }
                }));
    }

    /**
     * Turns a snapshot into objects. Returns null when loading failed or a document has a field
     * of the wrong type (then the card keeps its old text instead of the app crashing).
     */
    private <T> List<T> read(QuerySnapshot snapshot, Exception error, Class<T> type) {
        if (error != null || snapshot == null) {
            Log.e(TAG, "Loading " + type.getSimpleName() + " failed", error);
            return null;
        }
        try {
            return snapshot.toObjects(type);
        } catch (RuntimeException e) {
            Log.e(TAG, "A " + type.getSimpleName() + " document has a wrong field", e);
            return null;
        }
    }

    private void showNextExam(List<Exam> exams, String today) {
        if (exams.isEmpty()) {
            examSubjectText.setText(R.string.home_no_exams);
            examDetailText.setVisibility(View.GONE);
            return;
        }
        Exam exam = exams.get(0);
        examSubjectText.setText(exam.getSubject());
        String detail = ProjectAdapter.countdownText(this, DateUtils.daysUntil(exam.getDate()));
        if (exam.getStudyDates() != null && exam.getStudyDates().contains(today)) {
            detail = getString(R.string.home_exam_detail, detail, getString(R.string.home_study_day_today));
        }
        examDetailText.setText(detail);
        examDetailText.setVisibility(View.VISIBLE);
    }

    private void showLessons(List<ScheduleEntry> lessons) {
        if (lessons.isEmpty()) {
            lessonText.setText(R.string.home_no_lessons);
            lessonDetailText.setVisibility(View.GONE);
            return;
        }
        // Sort by start time in Java (sorting in the query would need a composite index).
        Collections.sort(lessons, (a, b) -> Integer.compare(
                ScheduleUtils.toMinutes(a.getStartTime()), ScheduleUtils.toMinutes(b.getStartTime())));

        String now = ScheduleUtils.nowHHmm();
        ScheduleEntry current = null;
        ScheduleEntry next = null;
        for (ScheduleEntry lesson : lessons) {
            if (ScheduleUtils.isNow(lesson.getStartTime(), lesson.getEndTime(), now)) {
                current = lesson;
            } else if (next == null
                    && ScheduleUtils.toMinutes(lesson.getStartTime()) > ScheduleUtils.toMinutes(now)) {
                next = lesson; // the first lesson that has not started yet
            }
        }

        ScheduleEntry shown;
        if (current != null) {
            lessonText.setText(getString(R.string.home_lesson_now, current.getSubject(), current.getEndTime()));
            shown = current;
        } else if (next != null) {
            lessonText.setText(getString(R.string.home_lesson_next, next.getSubject(), next.getStartTime()));
            shown = next;
        } else {
            lessonText.setText(R.string.home_lessons_done);
            shown = null;
        }

        String count = getResources().getQuantityString(R.plurals.home_lesson_count,
                lessons.size(), lessons.size());
        if (shown != null && shown.getRoom() != null && !shown.getRoom().isEmpty()) {
            count = getString(R.string.home_exam_detail,
                    getString(R.string.home_lesson_room, shown.getRoom()), count);
        }
        lessonDetailText.setText(count);
        lessonDetailText.setVisibility(View.VISIBLE);
    }

    private void showProjects(List<Project> projects) {
        int overdue = 0;
        for (Project project : projects) {
            if (DateUtils.daysUntil(project.getDueDate()) < 0) {
                overdue++;
            }
        }
        projectsValue.setText(String.valueOf(projects.size()));
        projectsDetail.setText(overdue > 0
                ? getString(R.string.home_overdue, overdue)
                : getString(R.string.home_open_projects));
    }
}
