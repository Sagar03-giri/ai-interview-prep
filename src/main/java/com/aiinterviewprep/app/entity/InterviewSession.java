package com.aiinterviewprep.app.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "interview_sessions")
public class InterviewSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 60)
    private String topic;

    @Column(nullable = false, length = 1000)
    private String questionPrompt;

    @Column(nullable = false, length = 4000)
    private String userAnswer;

    @Column(nullable = false)
    private int overallScore;

    @Column(nullable = false)
    private int technicalScore;

    @Column(nullable = false)
    private int communicationScore;

    @Column(nullable = false)
    private int problemSolvingScore;

    @Column(nullable = false)
    private int confidenceScore;

    @Column(length = 2000)
    private String keyFeedback;

    @Column(length = 2000)
    private String improvementTips;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    public InterviewSession() {
    }

    public Long getId() {
        return id;
    }

    public String getTopic() {
        return topic;
    }

    public void setTopic(String topic) {
        this.topic = topic;
    }

    public String getQuestionPrompt() {
        return questionPrompt;
    }

    public void setQuestionPrompt(String questionPrompt) {
        this.questionPrompt = questionPrompt;
    }

    public String getUserAnswer() {
        return userAnswer;
    }

    public void setUserAnswer(String userAnswer) {
        this.userAnswer = userAnswer;
    }

    public int getOverallScore() {
        return overallScore;
    }

    public void setOverallScore(int overallScore) {
        this.overallScore = overallScore;
    }

    public int getTechnicalScore() {
        return technicalScore;
    }

    public void setTechnicalScore(int technicalScore) {
        this.technicalScore = technicalScore;
    }

    public int getCommunicationScore() {
        return communicationScore;
    }

    public void setCommunicationScore(int communicationScore) {
        this.communicationScore = communicationScore;
    }

    public int getProblemSolvingScore() {
        return problemSolvingScore;
    }

    public void setProblemSolvingScore(int problemSolvingScore) {
        this.problemSolvingScore = problemSolvingScore;
    }

    public int getConfidenceScore() {
        return confidenceScore;
    }

    public void setConfidenceScore(int confidenceScore) {
        this.confidenceScore = confidenceScore;
    }

    public String getKeyFeedback() {
        return keyFeedback;
    }

    public void setKeyFeedback(String keyFeedback) {
        this.keyFeedback = keyFeedback;
    }

    public String getImprovementTips() {
        return improvementTips;
    }

    public void setImprovementTips(String improvementTips) {
        this.improvementTips = improvementTips;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}