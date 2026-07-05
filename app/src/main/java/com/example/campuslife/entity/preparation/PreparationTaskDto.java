package com.example.campuslife.entity.preparation;

import com.google.gson.annotations.SerializedName;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class PreparationTaskDto implements Serializable {
    public Long id;

    @SerializedName("activityId")
    private Long activityId;

    public String title;

    public String description;

    public String deadline;

    @SerializedName("ownerId")
    private Long ownerId;

    @SerializedName("ownerName")
    private String ownerName;

    @SerializedName(value = "assigneeId", alternate = { "assignedToId" })
    public Long assigneeId;

    @SerializedName(value = "assigneeName", alternate = { "assignedToName" })
    public String assigneeName;

    public String status;

    @SerializedName(value = "isFinancial", alternate = { "financial" })
    private Boolean financial;

    @SerializedName("isCheckinScanner")
    private Boolean checkinScanner;

    @SerializedName("allocatedAmount")
    private Double allocatedAmount;

    @SerializedName(value = "completionProofUrls", alternate = {"proofUrls"})
    private List<String> completionProofUrls;

    @SerializedName(value = "role", alternate = {"myRole", "taskRole", "memberRole", "assigneeRole", "ownerRole"})
    private String role;

    public Double getAllocatedAmount() {
        return allocatedAmount;
    }

    public void setAllocatedAmount(Double allocatedAmount) {
        this.allocatedAmount = allocatedAmount;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getActivityId() {
        return activityId;
    }

    public void setActivityId(Long activityId) {
        this.activityId = activityId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getDeadline() {
        return deadline;
    }

    public void setDeadline(String deadline) {
        this.deadline = deadline;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public void setOwnerName(String ownerName) {
        this.ownerName = ownerName;
    }

    public Long getAssigneeId() {
        return assigneeId;
    }

    public void setAssigneeId(Long assigneeId) {
        this.assigneeId = assigneeId;
    }

    public String getAssigneeName() {
        return assigneeName;
    }

    public void setAssigneeName(String assigneeName) {
        this.assigneeName = assigneeName;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public boolean isFinancial() {
        return Boolean.TRUE.equals(financial);
    }

    public void setFinancial(Boolean financial) {
        this.financial = financial;
    }

    public boolean isCheckinScanner() {
        return Boolean.TRUE.equals(checkinScanner);
    }

    public void setCheckinScanner(Boolean checkinScanner) {
        this.checkinScanner = checkinScanner;
    }

    public List<String> getCompletionProofUrls() {
        return completionProofUrls == null ? new ArrayList<>() : completionProofUrls;
    }

    public void setCompletionProofUrls(List<String> completionProofUrls) {
        this.completionProofUrls = completionProofUrls;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }
}
