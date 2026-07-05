package com.example.campuslife.entity;

import com.google.gson.annotations.SerializedName;

public class ActivityReportRespone {
    private Long id;
    private Task task;
    private String status;
    @SerializedName(value = "deadline", alternate = {"dueDate", "dueAt"})
    private String deadline;
    @SerializedName(value = "description", alternate = {"taskDescription", "details"})
    private String description;
    @SerializedName(value = "activityName", alternate = {"eventName"})
    private String activityName;
    @SerializedName(value = "submittedAt", alternate = {"submissionTime", "submittedDate"})
    private String submittedAt;




    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Task getTask() { return task; }
    public void setTask(Task task) { this.task = task; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getDeadline() {
        if (task != null && hasText(task.getDeadline())) {
            return task.getDeadline();
        }
        return deadline;
    }

    public void setDeadline(String deadline) {
        this.deadline = deadline;
    }

    public String getDescription() {
        if (task != null && hasText(task.getDescription())) {
            return task.getDescription();
        }
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getSubmittedAt() {
        return submittedAt;
    }

    public void setSubmittedAt(String submittedAt) {
        this.submittedAt = submittedAt;
    }

    public String getActivityName() {
        return activityName;
    }

    public void setActivityName(String activityName) {
        this.activityName = activityName;
    }

    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }
}
