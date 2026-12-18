package com.interviewprep.model;
import jakarta.persistence.*;
import java.time.Instant;
@Entity
@Table(name="interview_answers")
public class InterviewAnswer extends BaseEntity {
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="interview_id") private Interview interview;
     private Long questionId;
    @Column(nullable=false) private int position;
    @Column(nullable=false,length=3000) private String questionText;
    @Column(nullable=false,length=6000) private String expectedAnswer;
    @Column(nullable=false,length=3000) private String keyPoints;
    @Column(nullable=false,length=100) private String topic;
    @Column(nullable=false,length=100) private String category;
    @Column(nullable=false,length=20) private String source;
    @Lob private String userAnswer;
     private Double score;
    @Lob private String evaluationJson;
     private Instant answeredAt;
    public Interview getInterview() { return interview; }
    public void setInterview(Interview interview) { this.interview = interview; }
    public Long getQuestionId() { return questionId; }
    public void setQuestionId(Long questionId) { this.questionId = questionId; }
    public int getPosition() { return position; }
    public void setPosition(int position) { this.position = position; }
    public String getQuestionText() { return questionText; }
    public void setQuestionText(String questionText) { this.questionText = questionText; }
    public String getExpectedAnswer() { return expectedAnswer; }
    public void setExpectedAnswer(String expectedAnswer) { this.expectedAnswer = expectedAnswer; }
    public String getKeyPoints() { return keyPoints; }
    public void setKeyPoints(String keyPoints) { this.keyPoints = keyPoints; }
    public String getTopic() { return topic; }
    public void setTopic(String topic) { this.topic = topic; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public String getUserAnswer() { return userAnswer; }
    public void setUserAnswer(String userAnswer) { this.userAnswer = userAnswer; }
    public Double getScore() { return score; }
    public void setScore(Double score) { this.score = score; }
    public String getEvaluationJson() { return evaluationJson; }
    public void setEvaluationJson(String evaluationJson) { this.evaluationJson = evaluationJson; }
    public Instant getAnsweredAt() { return answeredAt; }
    public void setAnsweredAt(Instant answeredAt) { this.answeredAt = answeredAt; }

}
