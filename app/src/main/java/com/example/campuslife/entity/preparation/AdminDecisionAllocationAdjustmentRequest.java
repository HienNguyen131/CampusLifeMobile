package com.example.campuslife.entity.preparation;

import java.util.List;

public class AdminDecisionAllocationAdjustmentRequest {
    private Boolean approved;
    private List<AllocationAdjustmentDecisionSourceRequest> sources;

    public AdminDecisionAllocationAdjustmentRequest(Boolean approved, List<AllocationAdjustmentDecisionSourceRequest> sources) {
        this.approved = approved;
        this.sources = sources;
    }

    public Boolean getApproved() {
        return approved;
    }

    public List<AllocationAdjustmentDecisionSourceRequest> getSources() {
        return sources;
    }
}
