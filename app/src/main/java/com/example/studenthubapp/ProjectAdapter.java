package com.example.studenthubapp;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class ProjectAdapter extends RecyclerView.Adapter<ProjectAdapter.ProjectViewHolder> {

    /** What the screen does when the user touches a row. */
    public interface Listener {
        void onDoneChanged(Project project, boolean done);

        void onDeleteClicked(Project project);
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
        holder.titleText.setText(project.getTitle());
        holder.detailsText.setText(holder.itemView.getContext().getString(
                R.string.project_details,
                project.getDueDate(),
                holder.itemView.getContext().getString(frameworkName(project.getFramework()))));

        // Remove the old listener first: this row may have just shown a different project.
        holder.doneCheckbox.setOnCheckedChangeListener(null);
        holder.doneCheckbox.setChecked(project.isDone());
        holder.doneCheckbox.setOnCheckedChangeListener(
                (buttonView, isChecked) -> listener.onDoneChanged(project, isChecked));

        holder.deleteButton.setOnClickListener(v -> listener.onDeleteClicked(project));
    }

    @Override
    public int getItemCount() {
        return projects.size();
    }

    /** Turns the stored value into the text the user sees. */
    private static int frameworkName(String framework) {
        if (Project.FRAMEWORK_COURSE.equals(framework)) {
            return R.string.framework_course;
        }
        if (Project.FRAMEWORK_EXTERNAL.equals(framework)) {
            return R.string.framework_external;
        }
        return R.string.framework_school;
    }

    static class ProjectViewHolder extends RecyclerView.ViewHolder {
        final TextView titleText;
        final TextView detailsText;
        final CheckBox doneCheckbox;
        final ImageButton deleteButton;

        ProjectViewHolder(@NonNull View itemView) {
            super(itemView);
            titleText = itemView.findViewById(R.id.projectTitleText);
            detailsText = itemView.findViewById(R.id.projectDueDateText);
            doneCheckbox = itemView.findViewById(R.id.projectDoneCheckbox);
            deleteButton = itemView.findViewById(R.id.projectDeleteButton);
        }
    }
}
