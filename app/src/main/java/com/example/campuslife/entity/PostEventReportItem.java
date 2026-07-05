package com.example.campuslife.entity;

public class PostEventReportItem {
    public static final String STATUS_PENDING = "PENDING";
    public static final String STATUS_ASSIGNED = "ASSIGNED";
    public static final String STATUS_IN_PROGRESS = "IN_PROGRESS";
    public static final String STATUS_COMPLETED = "COMPLETED";
    public static final String STATUS_OVERDUE = "OVERDUE";

    private Long id;
    private Long taskId;
    private String name;
    private String activityName;
    private String deadline;
    private String description;
    private String status;
    private String submittedAt;
    private String gradedAt;
    private Boolean passed;
    private Double score;
    private String result;
    private String feedback;

    public PostEventReportItem() {
    }

    public PostEventReportItem(Long id, String name, String deadline) {
        this.id = id;
        this.name = name;
        this.deadline = deadline;
        this.status = STATUS_PENDING;
    }

    public PostEventReportItem(Long id, String name, String deadline, String status) {
        this.id = id;
        this.name = name;
        this.deadline = deadline;
        this.status = status;
    }

    public PostEventReportItem(Long id, Long taskId, String name, String deadline, String status) {
        this.id = id;
        this.taskId = taskId;
        this.name = name;
        this.deadline = deadline;
        this.status = status;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getTaskId() {
        return taskId;
    }

    public void setTaskId(Long taskId) {
        this.taskId = taskId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getActivityName() {
        return activityName;
    }

    public void setActivityName(String activityName) {
        this.activityName = activityName;
    }

    public String getDeadline() {
        return deadline;
    }

    public void setDeadline(String deadline) {
        this.deadline = deadline;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public boolean isCompleted() {
        return STATUS_COMPLETED.equalsIgnoreCase(status) || isGraded() || hasText(submittedAt);
    }

    public String getSubmittedAt() {
        return submittedAt;
    }

    public void setSubmittedAt(String submittedAt) {
        this.submittedAt = submittedAt;
    }

    public String getGradedAt() {
        return gradedAt;
    }

    public void setGradedAt(String gradedAt) {
        this.gradedAt = gradedAt;
    }

    public Boolean getPassed() {
        return passed;
    }

    public void setPassed(Boolean passed) {
        this.passed = passed;
    }

    public Double getScore() {
        return score;
    }

    public void setScore(Double score) {
        this.score = score;
    }

    public String getResult() {
        return result;
    }

    public void setResult(String result) {
        this.result = result;
    }

    public String getFeedback() {
        return feedback;
    }

    public void setFeedback(String feedback) {
        this.feedback = feedback;
    }

    public boolean isGraded() {
        return passed != null
                || hasText(result)
                || hasText(feedback)
                || "GRADED".equalsIgnoreCase(status)
                || "REVIEWED".equalsIgnoreCase(status);
    }

    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }
}
