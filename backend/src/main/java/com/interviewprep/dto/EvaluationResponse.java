package com.interviewprep.dto;
import java.util.List;
public record EvaluationResponse(double score,List<String> correctPoints,List<String> missingPoints,
    String feedback,String improvedAnswer,Double technicalKnowledge,Double communication,Double accuracy,String evaluator) { }
