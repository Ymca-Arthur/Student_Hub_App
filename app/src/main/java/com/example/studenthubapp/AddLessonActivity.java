package com.example.studenthubapp;

import android.app.TimePickerDialog;
import android.os.Bundle;
import android.util.Log;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.Calendar;

/**
 * A form for one lesson. It adds a new lesson, or edits one when it is opened with the extra "id"
 * (ScheduleActivity puts the lesson's fields in the Intent, so the form can be filled in).
 */
public class AddLessonActivity extends AppCompatActivity {

    // The names of the Intent extras. Public, so other screens use the same names.
    public static final String EXTRA_ID = "id";
    public static final String EXTRA_SUBJECT = "subject";
    public static final String EXTRA_DAY = "day"; // 1 = Sunday ... 6 = Friday
    public static final String EXTRA_START = "startTime";
    public static final String EXTRA_END = "endTime";
    public static final String EXTRA_ROOM = "room";
    public static final String EXTRA_TEACHER = "teacher";
    public static final String EXTRA_FRAMEWORK = "framework";

    private static final String KEY_START = "start";
    private static final String KEY_END = "end";
    private static final String TAG = "Firestore";

    private AutoCompleteTextView subjectInput;
    private Spinner daySpinner;
    private Button startButton;
    private Button endButton;
    private EditText roomInput;
    private EditText teacherInput;
    private RadioGroup frameworkGroup;

    private String startTime; // "HH:mm", null until the user picks it
    private String endTime;   // "HH:mm", null until the user picks it
    private String editId;    // null when adding a new lesson

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_add_lesson);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        subjectInput = findViewById(R.id.lessonSubjectInput);
        daySpinner = findViewById(R.id.lessonDaySpinner);
        startButton = findViewById(R.id.lessonStartButton);
        endButton = findViewById(R.id.lessonEndButton);
        roomInput = findViewById(R.id.lessonRoomInput);
        teacherInput = findViewById(R.id.lessonTeacherInput);
        frameworkGroup = findViewById(R.id.frameworkGroup); // from include_framework_group.xml

        Subjects.attachSuggestions(this, subjectInput);

        // The Spinner shows the day names from res/values/arrays_schedule.xml (Sunday ... Friday).
        ArrayAdapter<CharSequence> dayAdapter = ArrayAdapter.createFromResource(this,
                R.array.lesson_day_names, android.R.layout.simple_spinner_item);
        dayAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        daySpinner.setAdapter(dayAdapter);

        editId = getIntent().getStringExtra(EXTRA_ID);
        if (editId != null) {
            TextView titleText = findViewById(R.id.lessonFormTitle);
            titleText.setText(R.string.lesson_edit_title);
        }

        if (savedInstanceState != null) {
            // The phone rotated: the text fields, Spinner and radio buttons bring their own values
            // back by themselves (they have ids), but our two time variables are lost, so restore them.
            showStartTime(savedInstanceState.getString(KEY_START));
            showEndTime(savedInstanceState.getString(KEY_END));
        } else if (editId != null) {
            fillFormForEditing();
        } else {
            // A new lesson: open on the day of the tab the user came from (today if there was none).
            int today = Calendar.getInstance().get(Calendar.DAY_OF_WEEK);
            int day = getIntent().getIntExtra(EXTRA_DAY, ScheduleUtils.tabToDay(ScheduleUtils.todayTab(today)));
            selectDay(day);
        }

        startButton.setOnClickListener(v -> pickStartTime());
        endButton.setOnClickListener(v -> pickEndTime());
        findViewById(R.id.lessonSaveButton).setOnClickListener(v -> save());
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(KEY_START, startTime);
        outState.putString(KEY_END, endTime);
    }

    /** Puts the lesson that came in the Intent into the form. */
    private void fillFormForEditing() {
        subjectInput.setText(getIntent().getStringExtra(EXTRA_SUBJECT));
        selectDay(getIntent().getIntExtra(EXTRA_DAY, ScheduleUtils.FIRST_DAY));
        showStartTime(getIntent().getStringExtra(EXTRA_START));
        showEndTime(getIntent().getStringExtra(EXTRA_END));
        roomInput.setText(getIntent().getStringExtra(EXTRA_ROOM));
        teacherInput.setText(getIntent().getStringExtra(EXTRA_TEACHER));
        frameworkGroup.check(Frameworks.radioId(getIntent().getStringExtra(EXTRA_FRAMEWORK)));
    }

    /** Day 1 (Sunday) is row 0 of the Spinner ... day 6 (Friday) is row 5. */
    private void selectDay(int day) {
        if (day < ScheduleUtils.FIRST_DAY || day > ScheduleUtils.LAST_DAY) {
            day = ScheduleUtils.FIRST_DAY;
        }
        daySpinner.setSelection(day - 1);
    }

    private void pickStartTime() {
        // Open the clock on the time already picked, or on 08:00.
        int minutes = ScheduleUtils.toMinutes(startTime);
        if (minutes < 0) {
            minutes = 8 * 60;
        }
        new TimePickerDialog(this,
                (view, hour, minute) -> showStartTime(ScheduleUtils.formatTime(hour, minute)),
                minutes / 60, minutes % 60,
                true) // true = 24-hour clock, as in Israeli school timetables
                .show();
    }

    private void pickEndTime() {
        // Open the clock on the end already picked, or 45 minutes (one school lesson) after the start.
        int minutes = ScheduleUtils.toMinutes(endTime);
        if (minutes < 0) {
            int start = ScheduleUtils.toMinutes(startTime);
            minutes = start < 0 ? 8 * 60 + 45 : Math.min(start + 45, 23 * 60 + 59);
        }
        new TimePickerDialog(this,
                (view, hour, minute) -> showEndTime(ScheduleUtils.formatTime(hour, minute)),
                minutes / 60, minutes % 60,
                true)
                .show();
    }

    private void showStartTime(String time) {
        startTime = time;
        if (time != null) {
            startButton.setText(getString(R.string.lesson_start_value, time));
        }
    }

    private void showEndTime(String time) {
        endTime = time;
        if (time != null) {
            endButton.setText(getString(R.string.lesson_end_value, time));
        }
    }

    private void save() {
        if (!FirestorePaths.isSignedIn()) {
            // Saving needs the user's id (FirestorePaths). Rare: only if sign-in was lost.
            Toast.makeText(this, R.string.not_signed_in, Toast.LENGTH_LONG).show();
            return;
        }
        String subject = subjectInput.getText().toString().trim();
        if (subject.isEmpty()) {
            subjectInput.setError(getString(R.string.subject_missing));
            return;
        }
        if (startTime == null || endTime == null) {
            Toast.makeText(this, R.string.lesson_times_missing, Toast.LENGTH_SHORT).show();
            return;
        }
        // Compare as minutes: 08:45 is 525 and 08:00 is 480, so 525 > 480 means the end is later.
        if (ScheduleUtils.toMinutes(endTime) <= ScheduleUtils.toMinutes(startTime)) {
            Toast.makeText(this, R.string.lesson_end_before_start, Toast.LENGTH_SHORT).show();
            return;
        }

        int day = daySpinner.getSelectedItemPosition() + 1; // row 0 is Sunday (1)
        String room = roomInput.getText().toString().trim();
        String teacher = teacherInput.getText().toString().trim();
        String framework = Frameworks.fromRadioId(frameworkGroup.getCheckedRadioButtonId());
        ScheduleEntry lesson = new ScheduleEntry(subject, day, startTime, endTime, room, teacher, framework);

        // We don't wait for the server: Firestore updates the list on the phone right away.
        if (editId == null) {
            FirestorePaths.schedule()
                    .add(lesson)
                    .addOnFailureListener(e -> Log.e(TAG, "Saving the lesson failed", e));
        } else {
            // set() on the same document replaces the old lesson with the new values.
            FirestorePaths.schedule()
                    .document(editId)
                    .set(lesson)
                    .addOnFailureListener(e -> Log.e(TAG, "Updating the lesson failed", e));
        }
        finish(); // close the form and go back to the timetable
    }
}
