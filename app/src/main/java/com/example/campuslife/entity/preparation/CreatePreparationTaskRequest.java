package com.example.campuslife.entity.preparation;

public class CreatePreparationTaskRequest {

    private Long ownerId;
    private String title;
    private String description;
    private String deadline;
    private Boolean isFinancial;
    private Boolean isCheckinScanner;

    public CreatePreparationTaskRequest(
            Long ownerId,
            String title,
            String description,
            String deadline,
            Boolean isFinancial,
            Boolean isCheckinScanner) {
        this.ownerId = ownerId;
        this.title = title;
        this.description = description;
        this.deadline = deadline;
        this.isFinancial = isFinancial;
        this.isCheckinScanner = isCheckinScanner;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getDeadline() {
        return deadline;
    }

    public Boolean getIsFinancial() {
        return isFinancial;
    }

    public Boolean getIsCheckinScanner() {
        return isCheckinScanner;
    }
}
