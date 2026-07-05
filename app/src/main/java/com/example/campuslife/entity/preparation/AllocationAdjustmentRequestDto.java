package com.example.campuslife.entity.preparation;

public class AllocationAdjustmentRequestDto {
    private Long id;
    private Long activityId;
    private Long taskId;
    private String amount;
    private String description;
    private String status;
    private Long requestedById;
    private String requestedByName;
    private String decidedAt;
    private Long decidedById;
    private String createdAt;

    public Long getId() {
        return id;
    }

    public Long getActivityId() {
        return activityId;
    }

    public Long getTaskId() {
        return taskId;
    }

    public String getAmount() {
        return amount;
    }

    public String getDescription() {
        return description;
    }

    public String getStatus() {
        return status;
    }

    public Long getRequestedById() {
        return requestedById;
    }

    public String getRequestedByName() {
        return requestedByName;
    }

    public String getDecidedAt() {
        return decidedAt;
    }

    public Long getDecidedById() {
        return decidedById;
    }

    public String getCreatedAt() {
        return createdAt;
    }
}
