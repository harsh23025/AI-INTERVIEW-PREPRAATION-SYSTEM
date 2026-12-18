package com.interviewprep.model;
import jakarta.persistence.*;
import java.time.Instant;
@Entity
@Table(name="interviews")
public class Interview extends BaseEntity {
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="user_id") private User user;
    @Column(nullable=false,length=100) private String jobRole;
    @Column(nullable=false,length=100) private String interviewType;
    @Column(nullable=false,length=20) private String difficulty;
    @Column(nullable=false) private int numberOfQuestions;
    @Column(nullable=false,length=20) private String status = "IN_PROGRESS";
    @Column(nullable=false,length=20) private String mode = "PRACTICE";
    @Column(nullable=false) private boolean followUps = false;
     private Double overallScore;
    @Column(nullable=false) private Instant startTime = Instant.now();
     private Instant endTime;
    @Lob private String resumeContext;
    @Column(length=2000) private String skillContext = "";
    @Column(length=40) private String experienceContext = "Fresher";
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public String getJobRole() { return jobRole; }
    public void setJobRole(String jobRole) { this.jobRole = jobRole; }
    public String getInterviewType() { return interviewType; }
    public void setInterviewType(String interviewType) { this.interviewType = interviewType; }
    public String getDifficulty() { return difficulty; }
    public void setDifficulty(String difficulty) { this.difficulty = difficulty; }
    public int getNumberOfQuestions() { return numberOfQuestions; }
    public void setNumberOfQuestions(int numberOfQuestions) { this.numberOfQuestions = numberOfQuestions; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getMode() { return mode; }
    public void setMode(String mode) { this.mode = mode; }
    public boolean getFollowUps() { return followUps; }
    public void setFollowUps(boolean followUps) { this.followUps = followUps; }
    public Double getOverallScore() { return overallScore; }
    public void setOverallScore(Double overallScore) { this.overallScore = overallScore; }
    public Instant getStartTime() { return startTime; }
    public void setStartTime(Instant startTime) { this.startTime = startTime; }
    public Instant getEndTime() { return endTime; }
    public void setEndTime(Instant endTime) { this.endTime = endTime; }
    public String getResumeContext() { return resumeContext; }
    public void setResumeContext(String resumeContext) { this.resumeContext = resumeContext; }
    public String getSkillContext() { return skillContext; }
    public void setSkillContext(String skillContext) { this.skillContext = skillContext; }
    public String getExperienceContext() { return experienceContext; }
    public void setExperienceContext(String experienceContext) { this.experienceContext = experienceContext; }

}
