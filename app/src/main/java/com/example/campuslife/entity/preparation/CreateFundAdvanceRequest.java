package com.example.campuslife.entity.preparation;

public class CreateFundAdvanceRequest {
    public Long studentId;
    public Long categoryId;
    public Double amount;

    public CreateFundAdvanceRequest(Long studentId, Long categoryId, Double amount) {
        this.studentId = studentId;
        this.categoryId = categoryId;
        this.amount = amount;
    }
}