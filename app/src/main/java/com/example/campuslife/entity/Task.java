package com.example.campuslife.entity;

import com.google.gson.annotations.SerializedName;

public  class Task {
    private Long id;
    @SerializedName(value = "name", alternate = {"title", "taskName"})
    private String name;
    @SerializedName(value = "deadline", alternate = {"dueDate", "dueAt"})
    private String deadline;
    @SerializedName(value = "description", alternate = {"taskDescription", "details"})
    private String description;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDeadline() { return deadline; }
    public void setDeadline(String deadline) { this.deadline = deadline; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
