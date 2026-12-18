package com.interviewprep.dto;
import jakarta.validation.constraints.*;
public record InterviewRequest(@NotBlank @Size(max=100) String jobRole,
    @NotBlank @Size(max=100) String interviewType,
    @NotBlank @Pattern(regexp="Easy|Medium|Hard") String difficulty,
    @Min(5) @Max(20) int numberOfQuestions, boolean useAi, boolean followUps) { }
