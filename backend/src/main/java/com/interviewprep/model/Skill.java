package com.interviewprep.model;
import jakarta.persistence.*;
import java.time.Instant;
@Entity
@Table(name="skills")
public class Skill extends BaseEntity {
    @Column(nullable=false,unique=true,length=80) private String skillName;
    public String getSkillName() { return skillName; }
    public void setSkillName(String skillName) { this.skillName = skillName; }

}
