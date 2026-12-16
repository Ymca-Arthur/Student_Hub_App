package com.example.studenthubapp;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.color.MaterialColors;

import java.util.ArrayList;
import java.util.List;

public class ProjectAdapter extends RecyclerView.Adapter<ProjectAdapter.ProjectViewHolder> {

    /** What the screen does when the user touches a row. */
    public interface Listener {
        void onDoneChanged(Project project, boolean done);

        void onDeleteClicked(Project project);

        /** A tap on the row itself: open the project for editing. */
        void onProjectClicked(Project project);
    }

    private final List<Project> projects = new ArrayList<>();
    private final Listener listener;

    public ProjectAdapter(Listener listener) {
        this.listener = listener;
    }

    /** Replaces the whole list and redraws it. */
    public void setProjects(List<Project> newProjects) {
        projects.clear();
        projects.addAll(newProjects);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ProjectViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View row = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_project, parent, false);
        return new ProjectViewHolder(row);
    }

    @Override
    public void onBindViewHolder(@NonNull ProjectViewHolder holder, int position) {
        Project project = projects.get(position);
        Context context = holder.itemView.getContext();
        int days = DateUtils.daysUntil(project.getDueDate());

        String frameworkName = context.getString(Frameworks.nameRes(project.getFramework()));

        holder.titleText.setText(project.getTitle());
        if (days == Integer.MAX_VALUE) {
            // The date is broken (typed by hand in the console?), so show it without a countdown.
            holder.detailsText.setText(context.getString(
                    R.string.project_details, project.getDueDate(), frameworkName));
        } else {
            holder.detailsText.setText(context.getString(R.string.project_details_countdown,
                    project.getDueDate(), countdownText(context, days), frameworkName));
        }

        // Rows are reused (that is what "Recycler" means), so every look we change for one
        // project must be set back for the next one. That is why each "if" has an "else".
        if (project.isDone()) {
            // Done: cross the title out and make the whole text lighter.
            holder.titleText.setPaintFlags(
                    holder.titleText.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            holder.titleText.setAlpha(0.5f);
            holder.detailsText.setAlpha(0.5f);
        } else {
            // "& ~FLAG" switches only that one flag off and keeps the others.
            holder.titleText.setPaintFlags(
                    holder.titleText.getPaintFlags() & ~Paint.STRIKE_THRU_TEXT_FLAG);
            holder.titleText.setAlpha(1f);
            holder.detailsText.setAlpha(1f);
        }

        // Late and not done yet: the date line turns red. The red comes from the theme
        // (colorError), so it also looks right in dark mode.
        boolean overdue = days < 0 && !project.isDone();
        if (overdue) {
            // (colorError is declared by the AppCompat library, so its id is in androidx.appcompat.R.)
            holder.detailsText.setTextColor(MaterialColors.getColor(
                    holder.detailsText, androidx.appcompat.R.attr.colorError));
        } else {
            holder.detailsText.setTextColor(holder.normalDetailsColors);
        }

        // Remove the old listener first: this row may have just shown a different project.
        holder.doneCheckbox.setOnCheckedChangeListener(null);
        holder.doneCheckbox.setChecked(project.isDone());
        holder.doneCheckbox.setOnCheckedChangeListener(
                (buttonView, isChecked) -> listener.onDoneChanged(project, isChecked));

        holder.deleteButton.setOnClickListener(v -> listener.onDeleteClicked(project));
        holder.itemView.setOnClickListener(v -> listener.onProjectClicked(project));
    }

    @Override
    public int getItemCount() {
        return projects.size();
    }

    /** 0 → "Today", 1 → "Tomorrow", 5 → "In 5 days", -3 → "3 days ago". */
    static String countdownText(Context context, int days) {
        if (days == 0) {
            return context.getString(R.string.today);
        }
        if (days == 1) {
            return context.getString(R.string.tomorrow);
        }
        if (days == -1) {
            return context.getString(R.string.yesterday);
        }
        if (days > 1) {
            return context.getString(R.string.in_days, days);
        }
        return context.getString(R.string.days_ago, -days);
    }

    static class ProjectViewHolder extends RecyclerView.ViewHolder {
        final TextView titleText;
        final TextView detailsText;
        final CheckBox doneCheckbox;
        final View deleteButton; // View: we only need setOnClickListener, so any kind of button works
        // The normal text colour of the date line, kept so a row can go back from red.
        final ColorStateList normalDetailsColors;

        ProjectViewHolder(@NonNull View itemView) {
            super(itemView);
            titleText = itemView.findViewById(R.id.projectTitleText);
            detailsText = itemView.findViewById(R.id.projectDueDateText);
            doneCheckbox = itemView.findViewById(R.id.projectDoneCheckbox);
            deleteButton = itemView.findViewById(R.id.projectDeleteButton);
            normalDetailsColors = detailsText.getTextColors();
        }
    }
}
