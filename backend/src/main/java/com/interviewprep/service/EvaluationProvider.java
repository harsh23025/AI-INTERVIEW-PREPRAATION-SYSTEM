package com.interviewprep.service;
import com.interviewprep.dto.EvaluationResponse;
import com.interviewprep.model.*;
public interface EvaluationProvider {
    EvaluationResponse evaluate(Interview interview,InterviewAnswer question,String answer);
}
