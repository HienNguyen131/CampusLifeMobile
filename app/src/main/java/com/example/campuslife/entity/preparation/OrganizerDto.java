package com.example.campuslife.entity.preparation;

import com.google.gson.annotations.SerializedName;

import java.io.Serializable;

public class OrganizerDto implements Serializable {
    @SerializedName("studentId")
    private Long studentId;

    @SerializedName(value = "fullName", alternate = {"studentName", "name"})
    private String fullName;

    @SerializedName(value = "isPrepSupervisor", alternate = {"prepSupervisor"})
    private boolean prepSupervisor;

    public Long getStudentId() {
        return studentId;
    }

    public String getFullName() {
        return fullName;
    }

    public boolean isPrepSupervisor() {
        return prepSupervisor;
    }
}
