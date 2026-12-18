package com.interviewprep.model;
import jakarta.persistence.*;
import java.time.Instant;
@Entity
@Table(name="questions")
public class Question extends BaseEntity {
    @Column(nullable=false,length=3000) private String questionText;
    @Column(nullable=false,length=6000) private String expectedAnswer;
    @Column(nullable=false,length=3000) private String keyPoints;
    @Column(nullable=false,length=100) private String category;
    @Column(nullable=false,length=20) private String difficulty;
    @Column(nullable=false,length=100) private String jobRole;
    @Column(nullable=false,length=100) private String topic;
    @Column(nullable=false) private boolean aiGenerated = false;
    public String getQuestionText() { return questionText; }
    public void setQuestionText(String questionText) { this.questionText = questionText; }
    public String getExpectedAnswer() { return expectedAnswer; }
    public void setExpectedAnswer(String expectedAnswer) { this.expectedAnswer = expectedAnswer; }
    public String getKeyPoints() { return keyPoints; }
    public void setKeyPoints(String keyPoints) { this.keyPoints = keyPoints; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getDifficulty() { return difficulty; }
    public void setDifficulty(String difficulty) { this.difficulty = difficulty; }
    public String getJobRole() { return jobRole; }
    public void setJobRole(String jobRole) { this.jobRole = jobRole; }
    public String getTopic() { return topic; }
    public void setTopic(String topic) { this.topic = topic; }
    public boolean getAiGenerated() { return aiGenerated; }
    public void setAiGenerated(boolean aiGenerated) { this.aiGenerated = aiGenerated; }

}
