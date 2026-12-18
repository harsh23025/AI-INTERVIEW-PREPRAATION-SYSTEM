package com.interviewprep.service;
import com.interviewprep.model.*;
import com.interviewprep.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import static com.interviewprep.service.Views.*;
@Service
public class PerformanceService {
    private final InterviewRepository interviews;private final InterviewAnswerRepository answers;
    private final InterviewService service;private final UserService users;
    public PerformanceService(InterviewRepository interviews,InterviewAnswerRepository answers,InterviewService service,UserService users) {
        this.interviews=interviews;this.answers=answers;this.service=service;this.users=users;
    }
    @Transactional(readOnly=true) public Map<String,Object> dashboard(String email,String mode) {
        var all=interviews.findByUserIdOrderByCreatedAtDesc(users.require(email).getId());
        var completed=all.stream().filter(i->i.getStatus().equals("COMPLETED") && i.getMode().equals(mode)).toList();
        List<InterviewAnswer> attempted=new ArrayList<>();
        completed.forEach(i->attempted.addAll(answers.findByInterviewIdOrderByPosition(i.getId())));
        Map<String,Double> topics=service.topicScores(attempted);
        Map<String,List<Double>> grouped=new TreeMap<>();attempted.forEach(a->grouped.computeIfAbsent(a.getCategory(),k->new ArrayList<>()).add(a.getScore()));
        Map<String,Double> categoryScores=new TreeMap<>();grouped.forEach((k,v)->categoryScores.put(k,round(v.stream().mapToDouble(Double::doubleValue).average().orElse(0)*10)));
        double average=completed.stream().mapToDouble(Interview::getOverallScore).average().orElse(0);
        Double latest=completed.isEmpty()?null:completed.getFirst().getOverallScore();
        Double first=completed.isEmpty()?null:completed.getLast().getOverallScore();
        var sorted=topics.entrySet().stream().sorted(Map.Entry.comparingByValue()).toList();
        var history=new ArrayList<>(completed);Collections.reverse(history);
        return map("mode",mode,"totalInterviews",completed.size(),"totalAllModes",all.stream().filter(i->i.getStatus().equals("COMPLETED")).count(),
            "averageScore",completed.isEmpty()?null:round(average),"bestScore",completed.stream().map(Interview::getOverallScore).max(Double::compareTo).orElse(null),
            "latestScore",latest,"strongestTopic",sorted.isEmpty()?null:sorted.getLast().getKey(),"weakestTopic",sorted.isEmpty()?null:sorted.getFirst().getKey(),
            "questionsAttempted",attempted.size(),"improvementPercentage",completed.size()<2 || first==0?null:round((latest-first)/first*100),
            "improvementPoints",completed.size()<2?null:round(latest-first),"topicScores",topics,"categoryScores",categoryScores,
            "history",history.stream().map(service::summary).toList(),"inProgress",all.stream().filter(i->i.getStatus().equals("IN_PROGRESS")).map(service::summary).toList());
    }
}
