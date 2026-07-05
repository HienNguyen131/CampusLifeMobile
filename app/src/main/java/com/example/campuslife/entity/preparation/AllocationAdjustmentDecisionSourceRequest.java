package com.example.campuslife.entity.preparation;

public class AllocationAdjustmentDecisionSourceRequest {
    private Long categoryId;
    private String amount;

    public AllocationAdjustmentDecisionSourceRequest() {
    }

    public AllocationAdjustmentDecisionSourceRequest(Long categoryId, String amount) {
        this.categoryId = categoryId;
        this.amount = amount;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public String getAmount() {
        return amount;
    }

    public void setAmount(String amount) {
        this.amount = amount;
    }
}
