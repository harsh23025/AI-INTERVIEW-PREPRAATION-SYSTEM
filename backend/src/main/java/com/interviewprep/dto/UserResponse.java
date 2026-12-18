package com.interviewprep.dto;
import com.interviewprep.model.User;
import java.time.Instant;
import java.util.List;
public record UserResponse(Long id,String name,String email,String role,boolean active,String phone,
    String targetRole,String experienceLevel,List<String> skills,Instant createdAt) {
    public static UserResponse from(User u) {
        return new UserResponse(u.getId(),u.getName(),u.getEmail(),u.getRole(),u.isActive(),u.getPhone(),u.getTargetRole(),
            u.getExperienceLevel(),u.getSkills().stream().map(s->s.getSkillName()).sorted().toList(),u.getCreatedAt());
    }
}
