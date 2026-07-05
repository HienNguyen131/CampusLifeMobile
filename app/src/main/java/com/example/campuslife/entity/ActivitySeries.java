package com.example.campuslife.entity;

import com.google.gson.annotations.SerializedName;
import com.google.gson.JsonElement;

public class ActivitySeries {
    private Long id;
    private String name;
    private String description;

    @SerializedName("registrationStartDate")
    private String registrationStartDate;

    @SerializedName("registrationDeadline")
    private String registrationDeadline;

    @SerializedName("milestonePoints")
    private JsonElement milestonePoints;

    private String scoreType;
    private Boolean requiresApproval;
    private Integer ticketQuantity;
    private Integer totalActivities;

    private String createdAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getRegistrationStartDate() {
        return registrationStartDate;
    }

    public void setRegistrationStartDate(String registrationStartDate) {
        this.registrationStartDate = registrationStartDate;
    }

    public String getRegistrationDeadline() {
        return registrationDeadline;
    }

    public void setRegistrationDeadline(String registrationDeadline) {
        this.registrationDeadline = registrationDeadline;
    }

    public String getMilestonePoints() {
        if (milestonePoints == null || milestonePoints.isJsonNull()) {
            return null;
        }
        if (milestonePoints.isJsonPrimitive()) {
            return milestonePoints.getAsString();
        }
        return milestonePoints.toString();
    }

    public void setMilestonePoints(JsonElement milestonePoints) {
        this.milestonePoints = milestonePoints;
    }

    public String getScoreType() {
        return scoreType;
    }

    public void setScoreType(String scoreType) {
        this.scoreType = scoreType;
    }

    public Boolean getRequiresApproval() {
        return requiresApproval;
    }

    public void setRequiresApproval(Boolean requiresApproval) {
        this.requiresApproval = requiresApproval;
    }

    public Integer getTicketQuantity() {
        return ticketQuantity;
    }

    public void setTicketQuantity(Integer ticketQuantity) {
        this.ticketQuantity = ticketQuantity;
    }

    public Integer getTotalActivities() {
        return totalActivities;
    }

    public void setTotalActivities(Integer totalActivities) {
        this.totalActivities = totalActivities;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }
}
