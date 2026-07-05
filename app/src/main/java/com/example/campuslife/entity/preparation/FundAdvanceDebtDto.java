package com.example.campuslife.entity.preparation;

public class FundAdvanceDebtDto {
    private Long studentId;
    private String studentName;
    private String holdingAmount;

    public Long getStudentId() {
        return studentId;
    }

    public void setStudentId(Long studentId) {
        this.studentId = studentId;
    }

    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String studentName) {
        this.studentName = studentName;
    }

    public String getHoldingAmount() {
        return holdingAmount;
    }

    public void setHoldingAmount(String holdingAmount) {
        this.holdingAmount = holdingAmount;
    }
}
