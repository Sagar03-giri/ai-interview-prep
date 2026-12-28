package com.aiinterviewprep.app.dto;

import java.util.List;

public class DashboardSummaryResponse {
    private long totalMockInterviews;
    private int averageScore;
    private String topSkill;
    private List<String> progressLabels;
    private List<Integer> progressScores;

    public long getTotalMockInterviews() {
        return totalMockInterviews;
    }

    public void setTotalMockInterviews(long totalMockInterviews) {
        this.totalMockInterviews = totalMockInterviews;
    }

    public int getAverageScore() {
        return averageScore;
    }

    public void setAverageScore(int averageScore) {
        this.averageScore = averageScore;
    }

    public String getTopSkill() {
        return topSkill;
    }

    public void setTopSkill(String topSkill) {
        this.topSkill = topSkill;
    }

    public List<String> getProgressLabels() {
        return progressLabels;
    }

    public void setProgressLabels(List<String> progressLabels) {
        this.progressLabels = progressLabels;
    }

    public List<Integer> getProgressScores() {
        return progressScores;
    }

    public void setProgressScores(List<Integer> progressScores) {
        this.progressScores = progressScores;
    }
}