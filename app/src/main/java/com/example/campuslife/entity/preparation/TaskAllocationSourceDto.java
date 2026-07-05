package com.example.campuslife.entity.preparation;

import com.google.gson.annotations.SerializedName;

public class TaskAllocationSourceDto {

    @SerializedName("categoryId")
    private Long categoryId;

    @SerializedName("categoryName")
    private String categoryName;

    @SerializedName("allocatedAmount")
    private String allocatedAmount;

    @SerializedName(value = "holdingAdvanceAmount", alternate = { "holdingAmount" })
    private String holdingAdvanceAmount;

    @SerializedName(value = "approvedSpentAmount", alternate = { "spentAmount" })
    private String approvedSpentAmount;

    @SerializedName("allocationRemainingAmount")
    private String allocationRemainingAmount;

    public Long getCategoryId() {
        return categoryId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public String getAllocatedAmount() {
        return allocatedAmount;
    }

    public String getHoldingAdvanceAmount() {
        return holdingAdvanceAmount;
    }

    public String getApprovedSpentAmount() {
        return approvedSpentAmount;
    }

    public String getAllocationRemainingAmount() {
        return allocationRemainingAmount;
    }
}
