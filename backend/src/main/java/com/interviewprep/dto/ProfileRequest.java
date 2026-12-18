package com.interviewprep.dto;
import jakarta.validation.constraints.*;
import java.util.List;
public record ProfileRequest(@NotBlank @Size(min=2,max=100) String name,
    @Pattern(regexp="[+0-9 ()-]{0,20}") String phone, @Size(max=100) String targetRole,
    @NotBlank @Pattern(regexp="Fresher|0-1 years|1-3 years|3[+] years") String experienceLevel,
    @NotNull @Size(max=20) List<@NotBlank @Size(max=80) String> skills) { }

