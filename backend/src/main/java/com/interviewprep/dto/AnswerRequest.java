package com.interviewprep.dto;
import jakarta.validation.constraints.*;
public record AnswerRequest(@NotNull Long answerId,@NotBlank @Size(max=10000) String answer) { }
