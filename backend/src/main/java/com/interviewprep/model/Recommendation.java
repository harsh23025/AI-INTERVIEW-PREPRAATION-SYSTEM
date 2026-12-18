package com.interviewprep.model;
import jakarta.persistence.*;
import java.time.Instant;
@Entity
@Table(name="recommendations")
public class Recommendation extends BaseEntity {
    @OneToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="interview_id",unique=true) private Interview interview;
    @Lob private String recommendationText;
    public Interview getInterview() { return interview; }
    public void setInterview(Interview interview) { this.interview = interview; }
    public String getRecommendationText() { return recommendationText; }
    public void setRecommendationText(String recommendationText) { this.recommendationText = recommendationText; }

}
