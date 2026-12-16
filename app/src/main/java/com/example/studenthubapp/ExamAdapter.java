package com.example.studenthubapp;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.color.MaterialColors;

import java.util.ArrayList;
import java.util.List;

/** Shows the exams in a RecyclerView: one item_exam.xml row per exam. */
public class ExamAdapter extends RecyclerView.Adapter<ExamAdapter.ExamViewHolder> {

    /** What the screen does when the user touches a row. */
    public interface Listener {
        void onExamClicked(Exam exam);

        void onDeleteClicked(Exam exam);
    }

    private final List<Exam> exams = new ArrayList<>();
    private final Listener listener;

    public ExamAdapter(Listener listener) {
        this.listener = listener;
    }

    /** Replaces the whole list and redraws it. */
    public void setExams(List<Exam> newExams) {
        exams.clear();
        exams.addAll(newExams);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ExamViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View row = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_exam, parent, false);
        return new ExamViewHolder(row);
    }

    @Override
    public void onBindViewHolder(@NonNull ExamViewHolder holder, int position) {
        Exam exam = exams.get(position);
        Context context = holder.itemView.getContext();

        holder.subjectText.setText(exam.getSubject());
        holder.detailsText.setText(context.getString(R.string.exam_details,
                exam.getDate(), context.getString(Frameworks.nameRes(exam.getFramework()))));

        // Topics: only show the line when there is something to show.
        String topics = exam.getTopics();
        if (topics == null || topics.trim().isEmpty()) {
            holder.topicsText.setVisibility(View.GONE);
        } else {
            holder.topicsText.setVisibility(View.VISIBLE);
            holder.topicsText.setText(topics);
        }

        // Countdown, in red when the exam is 0 to 3 days away.
        int days = exam.daysLeft();
        holder.countdownText.setText(countdown(context, days));
        if (days >= 0 && days <= 3) {
            // colorError is the theme's "warning red", so it also looks right in dark mode.
            // The attribute is declared by the AppCompat library, so its id is in androidx.appcompat.R.
            holder.countdownText.setTextColor(MaterialColors.getColor(holder.countdownText,
                    androidx.appcompat.R.attr.colorError));
        } else {
            // Rows are reused, so put the normal color back (this row may have been red before).
            holder.countdownText.setTextColor(holder.normalCountdownColors);
        }

        // Next study day: the first planned day that is today or later.
        String nextStudyDay = nextStudyDay(exam.getStudyDates(), DateUtils.today());
        if (nextStudyDay == null) {
            holder.nextStudyText.setVisibility(View.GONE);
        } else {
            holder.nextStudyText.setVisibility(View.VISIBLE);
            holder.nextStudyText.setText(context.getString(R.string.exam_next_study_day, nextStudyDay));
        }

        holder.itemView.setOnClickListener(v -> listener.onExamClicked(exam));
        holder.deleteButton.setOnClickListener(v -> listener.onDeleteClicked(exam));
    }

    @Override
    public int getItemCount() {
        return exams.size();
    }

    /** "Today", "Tomorrow", "In 5 days", "Yesterday" or "3 days ago". */
    private static String countdown(Context context, int days) {
        if (days == Integer.MAX_VALUE) {
            return ""; // the saved date is broken, DateUtils could not read it
        }
        if (days == 0) {
            return context.getString(R.string.today);
        }
        if (days == 1) {
            return context.getString(R.string.tomorrow);
        }
        if (days > 1) {
            return context.getString(R.string.in_days, days);
        }
        if (days == -1) {
            return context.getString(R.string.yesterday);
        }
        return context.getString(R.string.days_ago, -days);
    }

    /** The first date in the list that is today or later, or null if there is none. */
    private static String nextStudyDay(List<String> studyDates, String today) {
        if (studyDates == null) {
            return null;
        }
        String next = null;
        for (String date : studyDates) {
            // "yyyy-MM-dd" text compares like dates: compareTo() >= 0 means "today or later".
            if (date != null && date.compareTo(today) >= 0
                    && (next == null || date.compareTo(next) < 0)) {
                next = date;
            }
        }
        return next;
    }

    static class ExamViewHolder extends RecyclerView.ViewHolder {
        final TextView subjectText;
        final TextView detailsText;
        final TextView topicsText;
        final TextView countdownText;
        final TextView nextStudyText;
        final View deleteButton; // View: we only need setOnClickListener, so any kind of button works
        final ColorStateList normalCountdownColors; // the color from the XML, kept to undo the red

        ExamViewHolder(@NonNull View itemView) {
            super(itemView);
            subjectText = itemView.findViewById(R.id.examSubjectText);
            detailsText = itemView.findViewById(R.id.examDetailsText);
            topicsText = itemView.findViewById(R.id.examTopicsText);
            countdownText = itemView.findViewById(R.id.examCountdownText);
            nextStudyText = itemView.findViewById(R.id.examNextStudyText);
            deleteButton = itemView.findViewById(R.id.examDeleteButton);
            normalCountdownColors = countdownText.getTextColors();
        }
    }
}
