package com.example.campuslife.entity;

import com.google.gson.JsonElement;
import com.google.gson.annotations.SerializedName;

import java.util.List;

public class SubmissionResponse {
    private Long id;
    private String content;
    private List<String> fileUrls;
    private String submittedAt;
    private String status;
    private Double score;
    @SerializedName("isCompleted")
    private Boolean completed;
    @SerializedName(value = "passed", alternate = {"isPassed"})
    private JsonElement passed;
    @SerializedName(value = "result", alternate = {"gradeResult", "evaluationResult"})
    private JsonElement result;
    @SerializedName(value = "feedback", alternate = {"teacherFeedback", "reviewerComment", "comment"})
    private String feedback;
    @SerializedName(value = "gradedAt", alternate = {"reviewedAt", "evaluatedAt"})
    private String gradedAt;

    public Long getId() {
        return id;
    }
    public void setId(Long id) {
        this.id = id;
    }

    public String getContent() {
        return content;
    }
    public void setContent(String content) {
        this.content = content;
    }

    public List<String> getFileUrls() {
        return fileUrls;
    }
    public void setFileUrls(List<String> fileUrls) {
        this.fileUrls = fileUrls;
    }

    public String getSubmittedAt() {
        return submittedAt;
    }
    public void setSubmittedAt(String submittedAt) {
        this.submittedAt = submittedAt;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Boolean getPassed() {
        if (completed != null && hasGradeEvidence()) {
            return completed;
        }
        Boolean passedValue = parseResult(passed);
        return passedValue != null ? passedValue : parseResult(result);
    }

    public Double getScore() {
        return score;
    }

    public void setScore(Double score) {
        this.score = score;
    }

    public Boolean getCompleted() {
        return completed;
    }

    public void setCompleted(Boolean completed) {
        this.completed = completed;
    }

    public String getResultLabel() {
        Boolean passedValue = getPassed();
        if (passedValue != null) {
            return passedValue ? "Passed" : "Not passed";
        }
        return result != null && !result.isJsonNull() ? result.getAsString() : null;
    }

    public String getFeedback() {
        return feedback;
    }

    public void setFeedback(String feedback) {
        this.feedback = feedback;
    }

    public String getGradedAt() {
        return gradedAt;
    }

    public void setGradedAt(String gradedAt) {
        this.gradedAt = gradedAt;
    }

    public boolean isGraded() {
        return hasGradeEvidence()
                || hasText(result != null && !result.isJsonNull() ? result.getAsString() : null)
                || parseResult(passed) != null
                || "REVIEWED".equalsIgnoreCase(status);
    }

    private boolean hasGradeEvidence() {
        return score != null
                || hasText(feedback)
                || hasText(gradedAt)
                || "GRADED".equalsIgnoreCase(status)
                || "REVIEWED".equalsIgnoreCase(status);
    }

    private Boolean parseResult(JsonElement value) {
        if (value == null || value.isJsonNull() || !value.isJsonPrimitive()) {
            return null;
        }
        if (value.getAsJsonPrimitive().isBoolean()) {
            return value.getAsBoolean();
        }
        String text = value.getAsString();
        if ("true".equalsIgnoreCase(text)
                || "pass".equalsIgnoreCase(text)
                || "passed".equalsIgnoreCase(text)
                || "đạt".equalsIgnoreCase(text)) {
            return true;
        }
        if ("false".equalsIgnoreCase(text)
                || "fail".equalsIgnoreCase(text)
                || "failed".equalsIgnoreCase(text)
                || "không đạt".equalsIgnoreCase(text)) {
            return false;
        }
        return null;
    }

    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }
}
