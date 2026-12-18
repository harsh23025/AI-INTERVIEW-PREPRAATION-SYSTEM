package com.interviewprep.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.*;

// One Java object represents one row in the users table.
@Entity
@Table(name = "users")
public class User {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 100)
    private String name;
    @Column(nullable = false, unique = true, length = 254)
    private String email;
    @JsonIgnore
    @Column(name = "password", nullable = false, length = 60)
    private String passwordHash;
    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable=false, columnDefinition="varchar(20) default 'STUDENT'")
    private String role = "STUDENT";
    @Column(nullable=false, columnDefinition="boolean default true")
    private boolean active = true;
    @Column(length=20) private String phone;
    @Column(length=100) private String targetRole;
    @Column(length=40) private String experienceLevel = "Fresher";
    @ManyToMany
    @JoinTable(name="user_skills", joinColumns=@JoinColumn(name="user_id"), inverseJoinColumns=@JoinColumn(name="skill_id"))
    private Set<Skill> skills = new LinkedHashSet<>();
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public String getPhone() { return phone; }
    public String getTargetRole() { return targetRole; }
    public String getExperienceLevel() { return experienceLevel; }
    public Set<Skill> getSkills() { return skills; }
    public void updateProfile(String name, String phone, String targetRole, String experienceLevel, Set<Skill> skills) {
        this.name=name; this.phone=phone; this.targetRole=targetRole; this.experienceLevel=experienceLevel; this.skills=skills;
    }
    protected User() { } // Hibernate needs an empty constructor.

    public User(String name, String email, String passwordHash) {
        this.name = name;
        this.email = email;
        this.passwordHash = passwordHash;
        this.createdAt = Instant.now();
    }
    public Long getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public Instant getCreatedAt() { return createdAt; }
}
