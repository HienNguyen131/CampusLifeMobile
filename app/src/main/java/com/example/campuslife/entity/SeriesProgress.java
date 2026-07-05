package com.example.campuslife.entity;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public class SeriesProgress {
    private String seriesName;
    private Integer nextMilestonePoints;
    private String scoreType;
    private Map<String, Integer> milestonePoints;
    private Integer completedCount;
    private Long seriesId;
    private List<Long> completedActivityIds;
    private Long studentId;
    private String lastUpdated;
    private BigDecimal pointsEarned;
    private String currentMilestone;
    private Integer totalActivities;
    private Integer nextMilestoneCount;

    public String getSeriesName() {
        return seriesName;
    }

    public Integer getNextMilestonePoints() {
        return nextMilestonePoints;
    }

    public String getScoreType() {
        return scoreType;
    }

    public Map<String, Integer> getMilestonePoints() {
        return milestonePoints;
    }

    public Integer getCompletedCount() {
        return completedCount;
    }

    public Long getSeriesId() {
        return seriesId;
    }

    public List<Long> getCompletedActivityIds() {
        return completedActivityIds;
    }

    public Long getStudentId() {
        return studentId;
    }

    public String getLastUpdated() {
        return lastUpdated;
    }

    public BigDecimal getPointsEarned() {
        return pointsEarned;
    }

    public String getCurrentMilestone() {
        return currentMilestone;
    }

    public Integer getTotalActivities() {
        return totalActivities;
    }

    public Integer getNextMilestoneCount() {
        return nextMilestoneCount;
    }
}
