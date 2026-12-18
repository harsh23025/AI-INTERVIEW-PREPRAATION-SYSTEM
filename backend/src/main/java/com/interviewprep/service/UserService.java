package com.interviewprep.service;

import com.interviewprep.dto.*;
import com.interviewprep.exception.ApiException;
import com.interviewprep.model.User;
import com.interviewprep.repository.UserRepository;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService implements UserDetailsService {
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final com.interviewprep.repository.SkillRepository skills;

    public UserService(UserRepository users, PasswordEncoder passwordEncoder, com.interviewprep.repository.SkillRepository skills) {
        this.skills=skills;
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    public static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    public static void validatePasswordBytes(String password) {
        // BCrypt accepts at most 72 bytes, which may be fewer than 72 Unicode characters.
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Password must be at most 72 UTF-8 bytes.");
        }
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        validatePasswordBytes(request.password());
        String email = normalizeEmail(request.email());
        if (users.existsByEmail(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists.");
        }
        String name = request.name().trim();
        if (name.length() < 2) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Name must contain at least 2 characters.");
        }
        User user = new User(name, email, passwordEncoder.encode(request.password()));
        return UserResponse.from(users.saveAndFlush(user));
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) {
        User user = users.findByEmail(normalizeEmail(email))
            .orElseThrow(() -> new UsernameNotFoundException("Invalid credentials"));
        return org.springframework.security.core.userdetails.User.withUsername(user.getEmail())
            .password(user.getPasswordHash()).roles(user.getRole()).disabled(!user.isActive()).build();
    }

    @Transactional
    public UserResponse update(String email, ProfileRequest input) {
        User u = require(email);
        if(input.name().trim().length()<2) throw new ApiException(HttpStatus.BAD_REQUEST,"Name must contain at least 2 characters.");
        java.util.Set<com.interviewprep.model.Skill> selected=new java.util.LinkedHashSet<>();
        for(String name:input.skills().stream().map(String::trim).map(s->s.toLowerCase(Locale.ROOT)).distinct().toList()) {
            var skill=skills.findBySkillName(name).orElseGet(()->{
                var s=new com.interviewprep.model.Skill();s.setSkillName(name);return skills.save(s);
            });selected.add(skill);
        }
        u.updateProfile(input.name().trim(),input.phone(),input.targetRole(),input.experienceLevel(),selected);
        return UserResponse.from(u);
    }
    @Transactional(readOnly=true)
    public User require(String email) {
        User u=users.findByEmail(email).orElseThrow(()->new ApiException(HttpStatus.UNAUTHORIZED,"Please log in again."));
        if(!u.isActive()) throw new ApiException(HttpStatus.FORBIDDEN,"Your account is inactive. Contact the administrator.");
        return u;
    }
    @Transactional(readOnly = true)
    public UserResponse profile(String email) {
        return UserResponse.from(require(email));
    }
}
