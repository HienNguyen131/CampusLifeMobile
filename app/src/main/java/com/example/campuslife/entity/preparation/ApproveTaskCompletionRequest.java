package com.example.campuslife.entity.preparation;

public class ApproveTaskCompletionRequest {
    private Boolean approved;

    public ApproveTaskCompletionRequest(Boolean approved) {
        this.approved = approved;
    }

    public Boolean getApproved() {
        return approved;
    }
}
