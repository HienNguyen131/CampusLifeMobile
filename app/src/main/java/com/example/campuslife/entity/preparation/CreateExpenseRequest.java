package com.example.campuslife.entity.preparation;


import java.math.BigDecimal;

public class CreateExpenseRequest {

    private Long categoryId;
    private BigDecimal amount;
    private String description;
    private String evidenceUrl;

    public CreateExpenseRequest(Long categoryId, BigDecimal amount, String description, String evidenceUrl) {
        this.categoryId = categoryId;
        this.amount = amount;
        this.description = description;
        this.evidenceUrl = evidenceUrl;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getDescription() {
        return description;
    }

    public String getEvidenceUrl() {
        return evidenceUrl;
    }
}