package com.example.campuslife.entity.preparation;

import com.google.gson.annotations.SerializedName;

public class ExpenseCategorySuggestionDto {

    @SerializedName(value = "categoryId", alternate = {"id"})
    private Long categoryId;

    @SerializedName(value = "categoryName", alternate = {"name"})
    private String categoryName;

    @SerializedName(value = "allocationRemainingAmount", alternate = {"remainingAmount"})
    private Double allocationRemainingAmount;

    @SerializedName("cashAvailableAmount")
    private Double cashAvailableAmount;

    @SerializedName(value = "maxExpenseAmount", alternate = {"maxAllowedAmount", "maxAmount", "suggestedMaxAmount"})
    private Double maxExpenseAmount;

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

    public Double getMaxExpenseAmount() {
        return maxExpenseAmount;
    }

    public void setMaxExpenseAmount(Double maxExpenseAmount) {
        this.maxExpenseAmount = maxExpenseAmount;
    }

    public Double getDisplayLimitAmount() {
        if (maxExpenseAmount != null) {
            return maxExpenseAmount;
        }
        if (cashAvailableAmount != null) {
            return cashAvailableAmount;
        }
        return allocationRemainingAmount;
    }
}
