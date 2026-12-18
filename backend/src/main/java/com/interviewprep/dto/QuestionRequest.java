package com.interviewprep.dto;
import jakarta.validation.constraints.*;
public record QuestionRequest(@NotBlank @Size(max=3000) String questionText,
    @NotBlank @Size(max=6000) String expectedAnswer,@NotBlank @Size(max=3000) String keyPoints,
    @NotBlank @Size(max=100) String category,@Pattern(regexp="Easy|Medium|Hard") @NotNull String difficulty,
    @NotBlank @Size(max=100) String jobRole,@NotBlank @Size(max=100) String topic) { }
