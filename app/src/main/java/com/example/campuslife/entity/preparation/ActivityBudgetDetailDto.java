package com.example.campuslife.entity.preparation;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.List;

public class ActivityBudgetDetailDto {

    @SerializedName("id")
    private Long id;

    @SerializedName("activityId")
    private Long activityId;

    @SerializedName("totalAmount")
    private Double totalAmount;

    @SerializedName("categories")
    private List<BudgetCategoryDto> categories;

    public Long getId() {
        return id;
    }

    public Long getActivityId() {
        return activityId;
    }

    public Double getTotalAmount() {
        return totalAmount;
    }

    public List<BudgetCategoryDto> getCategories() {
        return categories == null ? new ArrayList<>() : categories;
    }
}
