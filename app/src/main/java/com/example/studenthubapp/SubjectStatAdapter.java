package com.example.studenthubapp;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/** Shows one row per subject: its name, its time ("2h 05m") and a bar to compare it with the others. */
public class SubjectStatAdapter extends RecyclerView.Adapter<SubjectStatAdapter.SubjectStatViewHolder> {

    private final List<SubjectStat> stats = new ArrayList<>();

    // The most minutes of any subject. Every bar's maximum is this number,
    // so the top subject gets a full bar and the others a part of it.
    private int topMinutes = 1;

    /** Replaces the whole list and redraws it. The list should be sorted, most minutes first. */
    public void setStats(List<SubjectStat> newStats) {
        stats.clear();
        stats.addAll(newStats);
        topMinutes = 1; // at least 1, so a bar never has a maximum of 0
        for (SubjectStat stat : stats) {
            topMinutes = Math.max(topMinutes, stat.getMinutes());
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public SubjectStatViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View row = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_subject_stat, parent, false);
        return new SubjectStatViewHolder(row);
    }

    @Override
    public void onBindViewHolder(@NonNull SubjectStatViewHolder holder, int position) {
        SubjectStat stat = stats.get(position);
        holder.subjectText.setText(stat.getSubject());
        holder.timeText.setText(
                StatsActivity.formatDuration(holder.itemView.getContext(), stat.getMinutes()));
        holder.bar.setMax(topMinutes);
        holder.bar.setProgress(stat.getMinutes());
    }

    @Override
    public int getItemCount() {
        return stats.size();
    }

    static class SubjectStatViewHolder extends RecyclerView.ViewHolder {
        final TextView subjectText;
        final TextView timeText;
        final ProgressBar bar;

        SubjectStatViewHolder(@NonNull View itemView) {
            super(itemView);
            subjectText = itemView.findViewById(R.id.timerStatSubjectText);
            timeText = itemView.findViewById(R.id.timerStatTimeText);
            bar = itemView.findViewById(R.id.timerStatBar);
        }
    }
}
