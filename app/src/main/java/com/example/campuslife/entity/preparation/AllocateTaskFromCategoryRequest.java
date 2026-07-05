package com.example.campuslife.entity.preparation;

public class AllocateTaskFromCategoryRequest {

    private Long categoryId;
    private String allocatedAmount;

    public AllocateTaskFromCategoryRequest(Long categoryId, String allocatedAmount) {
        this.categoryId = categoryId;
        this.allocatedAmount = allocatedAmount;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public String getAllocatedAmount() {
        return allocatedAmount;
    }
}
