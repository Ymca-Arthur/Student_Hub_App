package com.example.studenthubapp;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.color.MaterialColors;

import java.util.ArrayList;
import java.util.List;

/** Shows the lessons of one day as rows (layout: item_lesson.xml). */
public class ScheduleAdapter extends RecyclerView.Adapter<ScheduleAdapter.LessonViewHolder> {

    /** What the screen does when the user touches a row. */
    public interface Listener {
        void onLessonClicked(ScheduleEntry lesson);

        void onDeleteClicked(ScheduleEntry lesson);
    }

    private final List<ScheduleEntry> lessons = new ArrayList<>();
    private final Listener listener;
    // The time to compare with, as "HH:mm", or null when the list is not today's (then nothing is "now").
    private String nowTime;

    public ScheduleAdapter(Listener listener) {
        this.listener = listener;
    }

    /**
     * Replaces the whole list and redraws it.
     * nowTime is the current time when this is today's tab, or null for any other day.
     */
    public void setLessons(List<ScheduleEntry> newLessons, String nowTime) {
        lessons.clear();
        lessons.addAll(newLessons);
        this.nowTime = nowTime;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public LessonViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View row = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_lesson, parent, false);
        return new LessonViewHolder(row);
    }

    @Override
    public void onBindViewHolder(@NonNull LessonViewHolder holder, int position) {
        ScheduleEntry lesson = lessons.get(position);
        Context context = holder.itemView.getContext();

        holder.timeText.setText(context.getString(R.string.lesson_time_range,
                lesson.getStartTime(), lesson.getEndTime()));
        holder.subjectText.setText(lesson.getSubject());

        // "Room 12 · Cohen", or only the part that was filled in, or nothing at all.
        String details = details(context, lesson.getRoom(), lesson.getTeacher());
        holder.detailsText.setText(details);
        holder.detailsText.setVisibility(details.isEmpty() ? View.GONE : View.VISIBLE);

        // Highlight the lesson that is happening right now. Every branch sets the background,
        // because a recycled row may still have the colour from the lesson it showed before.
        boolean now = nowTime != null
                && ScheduleUtils.isNow(lesson.getStartTime(), lesson.getEndTime(), nowTime);
        if (now) {
            // A colour from the app's Material theme, so it also looks right in dark mode.
            holder.rowLayout.setBackgroundColor(MaterialColors.getColor(holder.rowLayout,
                    com.google.android.material.R.attr.colorSecondaryContainer));
            holder.nowLabel.setVisibility(View.VISIBLE);
        } else {
            holder.rowLayout.setBackground(null);
            holder.nowLabel.setVisibility(View.GONE);
        }

        holder.itemView.setOnClickListener(v -> listener.onLessonClicked(lesson));
        holder.deleteButton.setOnClickListener(v -> listener.onDeleteClicked(lesson));
    }

    @Override
    public int getItemCount() {
        return lessons.size();
    }

    /** Joins room and teacher with " · ", leaving out the empty ones. */
    private static String details(Context context, String room, String teacher) {
        boolean hasRoom = room != null && !room.trim().isEmpty();
        boolean hasTeacher = teacher != null && !teacher.trim().isEmpty();
        if (hasRoom && hasTeacher) {
            return context.getString(R.string.lesson_room_and_teacher,
                    context.getString(R.string.lesson_room_label, room.trim()), teacher.trim());
        }
        if (hasRoom) {
            return context.getString(R.string.lesson_room_label, room.trim());
        }
        if (hasTeacher) {
            return teacher.trim();
        }
        return "";
    }

    static class LessonViewHolder extends RecyclerView.ViewHolder {
        final View rowLayout; // only its background changes, and every View has a background
        final TextView timeText;
        final TextView nowLabel;
        final TextView subjectText;
        final TextView detailsText;
        final View deleteButton; // View: we only need setOnClickListener, so any kind of button works

        LessonViewHolder(@NonNull View itemView) {
            super(itemView);
            rowLayout = itemView.findViewById(R.id.lessonRowLayout);
            timeText = itemView.findViewById(R.id.lessonTimeText);
            nowLabel = itemView.findViewById(R.id.lessonNowLabel);
            subjectText = itemView.findViewById(R.id.lessonSubjectText);
            detailsText = itemView.findViewById(R.id.lessonDetailsText);
            deleteButton = itemView.findViewById(R.id.lessonDeleteButton);
        }
    }
}
