package com.example.campuslife.entity.preparation;

import com.google.gson.annotations.SerializedName;

public class BudgetCategoryDto {

    @SerializedName("id")
    private Long id;

    @SerializedName("name")
    private String name;

    @SerializedName("allocatedAmount")
    private Double allocatedAmount;

    @SerializedName("allocatedToTasksAmount")
    private Double allocatedToTasksAmount;

    @SerializedName("availableToAllocateAmount")
    private Double availableToAllocateAmount;

    @SerializedName("cashOutsideAmount")
    private Double cashOutsideAmount;

    @SerializedName("cashAvailableAmount")
    private Double cashAvailableAmount;

    @SerializedName("usedAmount")
    private Double usedAmount;

    @SerializedName("remainingAmount")
    private Double remainingAmount;

    @SerializedName("usedPercent")
    private Double usedPercent;

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Double getAllocatedAmount() {
        return allocatedAmount;
    }

    public Double getAllocatedToTasksAmount() {
        return allocatedToTasksAmount;
    }

    public Double getAvailableToAllocateAmount() {
        return availableToAllocateAmount;
    }

    public Double getCashOutsideAmount() {
        return cashOutsideAmount;
    }

    public Double getCashAvailableAmount() {
        return cashAvailableAmount;
    }

    public Double getUsedAmount() {
        return usedAmount;
    }

    public Double getRemainingAmount() {
        return remainingAmount;
    }

    public Double getUsedPercent() {
        return usedPercent;
    }
}
