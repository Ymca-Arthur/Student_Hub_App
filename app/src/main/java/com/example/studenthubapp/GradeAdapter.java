package com.example.studenthubapp;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/** Shows the grades in the RecyclerView: one row (item_grade.xml) per GradeEntry. */
public class GradeAdapter extends RecyclerView.Adapter<GradeAdapter.GradeViewHolder> {

    /** Below this the score is shown in red (55 is the pass mark in Israeli schools). */
    public static final double LOW_SCORE = 55;
    /** From this up the score is shown in green. */
    public static final double HIGH_SCORE = 90;

    /** What the screen does when the user touches a row. */
    public interface Listener {
        void onGradeClicked(GradeEntry grade);

        void onDeleteClicked(GradeEntry grade);
    }

    private final List<GradeEntry> grades = new ArrayList<>();
    private final Listener listener;

    public GradeAdapter(Listener listener) {
        this.listener = listener;
    }

    /** Replaces the whole list and redraws it. */
    public void setGrades(List<GradeEntry> newGrades) {
        grades.clear();
        grades.addAll(newGrades);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public GradeViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View row = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_grade, parent, false);
        return new GradeViewHolder(row);
    }

    @Override
    public void onBindViewHolder(@NonNull GradeViewHolder holder, int position) {
        GradeEntry grade = grades.get(position);
        Context context = holder.itemView.getContext();

        holder.subjectText.setText(grade.getSubject());
        holder.scoreText.setText(GradeCalculator.formatNumber(grade.getScore()));
        holder.detailsText.setText(context.getString(R.string.grade_row_details,
                GradeCalculator.formatNumber(grade.getWeight()),
                grade.getDate(),
                context.getString(Frameworks.nameRes(grade.getFramework()))));

        // Rows are reused, so every row must set its color, also back to the normal one.
        if (grade.getScore() < LOW_SCORE) {
            holder.scoreText.setTextColor(ContextCompat.getColor(context, R.color.grade_low));
        } else if (grade.getScore() >= HIGH_SCORE) {
            holder.scoreText.setTextColor(ContextCompat.getColor(context, R.color.grade_high));
        } else {
            holder.scoreText.setTextColor(holder.defaultScoreColors);
        }

        holder.itemView.setOnClickListener(v -> listener.onGradeClicked(grade));
        holder.deleteButton.setOnClickListener(v -> listener.onDeleteClicked(grade));
    }

    @Override
    public int getItemCount() {
        return grades.size();
    }

    static class GradeViewHolder extends RecyclerView.ViewHolder {
        final TextView subjectText;
        final TextView detailsText;
        final TextView scoreText;
        final View deleteButton; // View: we only need setOnClickListener, so any kind of button works
        // The theme's normal text color, remembered once so we can go back to it.
        final ColorStateList defaultScoreColors;

        GradeViewHolder(@NonNull View itemView) {
            super(itemView);
            subjectText = itemView.findViewById(R.id.gradeSubjectText);
            detailsText = itemView.findViewById(R.id.gradeDetailsText);
            scoreText = itemView.findViewById(R.id.gradeScoreText);
            deleteButton = itemView.findViewById(R.id.gradeDeleteButton);
            defaultScoreColors = scoreText.getTextColors();
        }
    }
}
