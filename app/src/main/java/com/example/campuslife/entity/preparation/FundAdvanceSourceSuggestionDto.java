package com.example.campuslife.entity.preparation;

public class FundAdvanceSourceSuggestionDto {
    public Long categoryId;
    public String categoryName;
    public Double allocationRemainingAmount;
    public Double cashAvailableAmount;
    public Double maxAdvanceAmount;

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public Double getAllocationRemainingAmount() {
        return allocationRemainingAmount;
    }

    public void setAllocationRemainingAmount(Double allocationRemainingAmount) {
        this.allocationRemainingAmount = allocationRemainingAmount;
    }

    public Double getCashAvailableAmount() {
        return cashAvailableAmount;
    }

    public void setCashAvailableAmount(Double cashAvailableAmount) {
        this.cashAvailableAmount = cashAvailableAmount;
    }

    public Double getMaxAdvanceAmount() {
        return maxAdvanceAmount;
    }

    public void setMaxAdvanceAmount(Double maxAdvanceAmount) {
        this.maxAdvanceAmount = maxAdvanceAmount;
    }
}