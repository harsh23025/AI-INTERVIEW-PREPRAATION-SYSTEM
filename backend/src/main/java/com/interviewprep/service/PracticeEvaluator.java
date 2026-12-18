package com.interviewprep.service;
import com.interviewprep.dto.EvaluationResponse;
import com.interviewprep.model.*;
import org.springframework.stereotype.Service;
import java.util.*;
import java.util.regex.Pattern;
@Service
public class PracticeEvaluator implements EvaluationProvider {
    @Override public EvaluationResponse evaluate(Interview interview,InterviewAnswer q,String answer) {
        List<String> found=new ArrayList<>(),missing=new ArrayList<>();
        for(String point:q.getKeyPoints().split("\\|")) {
            String key=point.trim(); if(key.isEmpty()) continue;
            boolean match=Pattern.compile("(?<![\\p{L}\\p{N}])"+Pattern.quote(key)+"(?![\\p{L}\\p{N}])",Pattern.CASE_INSENSITIVE|Pattern.UNICODE_CASE).matcher(answer).find();
            (match?found:missing).add(key);
        }
        double score=found.isEmpty()?0:Views.round(10.0*found.size()/(found.size()+missing.size()));
        return new EvaluationResponse(score,found,missing,
            "Practice keyword check only: "+found.size()+" of "+(found.size()+missing.size())+
            " reference terms detected. This cannot judge correctness, negation, or communication quality. Compare your explanation with the reference answer.",
            q.getExpectedAnswer(),null,null,null,"PRACTICE");
    }
}
