package com.interviewprep.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.interviewprep.dto.*;
import com.interviewprep.exception.ApiException;
import com.interviewprep.model.*;
import com.interviewprep.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.*;
import static com.interviewprep.service.Views.map;

@Service
public class InterviewService {
    private final InterviewRepository interviews;private final InterviewAnswerRepository answers;
    private final QuestionRepository questions;private final CatalogEntryRepository catalog;private final ResumeRepository resumes;
    private final RecommendationRepository recommendations;private final UserService users;private final AIService ai;
    private final PracticeEvaluator practice;private final ObjectMapper json;
    public InterviewService(InterviewRepository interviews,InterviewAnswerRepository answers,QuestionRepository questions,
        CatalogEntryRepository catalog,ResumeRepository resumes,RecommendationRepository recommendations,UserService users,AIService ai,PracticeEvaluator practice,ObjectMapper json) {
        this.interviews=interviews;this.answers=answers;this.questions=questions;this.catalog=catalog;this.resumes=resumes;
        this.recommendations=recommendations;this.users=users;this.ai=ai;this.practice=practice;this.json=json;
    }
    @Transactional(readOnly=true) public Map<String,Object> options() {
        return map("roles",catalog.findByKindOrderByName("ROLE").stream().map(CatalogEntry::getName).toList(),
            "categories",catalog.findByKindOrderByName("CATEGORY").stream().map(CatalogEntry::getName).toList(),"aiAvailable",ai.available());
    }
    @Transactional public Map<String,Object> start(String email,InterviewRequest input) {
        if(!List.of(5,10,15,20).contains(input.numberOfQuestions())) throw bad("Choose 5, 10, 15, or 20 questions.");
        if(!catalog.existsByKindAndName("ROLE",input.jobRole()) || !catalog.existsByKindAndName("CATEGORY",input.interviewType())) throw bad("Select a valid role and interview category.");
        if(input.useAi() && !ai.available()) throw bad("AI is not configured. Select Practice mode or configure the server API key.");
        if(input.followUps() && !input.useAi()) throw bad("Dynamic follow-ups require AI mode.");
        User user=users.require(email);Interview i=new Interview();i.setUser(user);i.setJobRole(input.jobRole());i.setInterviewType(input.interviewType());
        i.setDifficulty(input.difficulty());i.setNumberOfQuestions(input.numberOfQuestions());i.setMode(input.useAi()?"AI":"PRACTICE");i.setFollowUps(input.followUps());
        i.setSkillContext(String.join(", ",user.getSkills().stream().map(Skill::getSkillName).toList()));i.setExperienceContext(user.getExperienceLevel());
        if(input.interviewType().equals("Resume-Based Interview")) {
            var resume=resumes.findByUserId(user.getId()).orElseThrow(()->bad("Upload a resume before starting a resume-based interview."));
            i.setResumeContext(resume.getExtractedText());
        }
        interviews.saveAndFlush(i);generateNext(i,new ArrayList<>());return view(i);
    }
    private Interview owned(String email,Long id,boolean lock) {
        Interview i=(lock?interviews.lockById(id):interviews.findById(id)).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Interview not found."));
        if(!i.getUser().getId().equals(users.require(email).getId())) throw new ApiException(HttpStatus.NOT_FOUND,"Interview not found.");
        return i;
    }
    @Transactional(readOnly=true) public Map<String,Object> get(String email,Long id) { return view(owned(email,id,false)); }
    @Transactional public Map<String,Object> next(String email,Long id) {
        Interview i=owned(email,id,true);if(!i.getStatus().equals("IN_PROGRESS")) throw bad("This interview is already complete.");
        var list=answers.findByInterviewIdOrderByPosition(id);
        if(list.stream().anyMatch(a->a.getScore()==null)) return view(i); // Retry safely returns the pending question.
        if(list.size()>=i.getNumberOfQuestions()) throw bad("All questions are answered. Finish the interview.");
        generateNext(i,list);return view(i);
    }
    private void generateNext(Interview i,List<InterviewAnswer> previous) {
        Question q;
        boolean resume=i.getInterviewType().equals("Resume-Based Interview");
        boolean generate=i.getMode().equals("AI") && (resume || i.getFollowUps() || previous.size()%2==0);
        if(generate) q=questions.save(ai.generate(i,previous));
        else if(resume) q=resumeQuestion(i,previous.size());
        else {
            String category=i.getInterviewType().equals("Mixed Interview")?
                List.of("Technical Interview","HR Interview","Behavioral Interview").get(previous.size()%3):i.getInterviewType();
            var available=questions.findByDifficultyOrderById(i.getDifficulty()).stream()
                .filter(v->!v.getAiGenerated() && v.getCategory().equals(category))
                .filter(v->v.getJobRole().equals(i.getJobRole()) || (!category.equals("Technical Interview") && v.getJobRole().equals("General Placement Interview")))
                .filter(v->previous.stream().noneMatch(a->a.getQuestionText().equals(v.getQuestionText()))).toList();
            if(available.isEmpty()) {
                if(i.getMode().equals("AI")) q=questions.save(ai.generate(i,previous));
                else throw bad("No unused matching question found. Ask an admin to add questions, or use AI mode.");
            } else { q=available.get(new Random().nextInt(available.size())); }
        }
        InterviewAnswer a=new InterviewAnswer();a.setInterview(i);a.setQuestionId(q.getId());a.setPosition(previous.size()+1);
        a.setQuestionText(q.getQuestionText());a.setExpectedAnswer(q.getExpectedAnswer());a.setKeyPoints(q.getKeyPoints());
        a.setTopic(q.getTopic());a.setCategory(q.getCategory());a.setSource(q.getAiGenerated()?"AI":resume?"RESUME_TEMPLATE":"QUESTION_BANK");answers.save(a);
    }
    private Question resumeQuestion(Interview i,int index) {
        String[] prompts={"Explain your main responsibility","Describe a technical challenge","Explain a design decision","How did you test the result",
            "What would you improve","How did you measure success","Describe a trade-off","Explain the technologies you chose",
            "How did you collaborate","What did you learn","How did you debug an issue","Describe an alternative approach",
            "How did you manage your time","Explain a database or data decision","How did you handle feedback","Describe an edge case",
            "How would you scale this work","What security concerns did you consider","How would you explain it to a non-technical person","How does this prepare you for your target role"};
        var lines=Arrays.stream(i.getResumeContext().split("\\R")).map(String::trim).filter(s->s.length()>12).toList();
        String excerpt=lines.isEmpty()?"your resume":lines.get(index%lines.size());excerpt=excerpt.substring(0,Math.min(200,excerpt.length()));
        Question q=new Question();q.setQuestionText(prompts[index]+" in relation to this resume detail: “"+excerpt+"”.");q.setTopic("Resume experience");q.setCategory("Resume-Based Interview");
        q.setExpectedAnswer("Use a real example from your resume. Describe the situation and task, explain your own action and the result, and state a lesson learned. Do not invent achievements.");
        q.setKeyPoints("situation|task|action|result");return q;
    }
    @Transactional public Map<String,Object> answer(String email,Long id,AnswerRequest input) {
        Interview i=owned(email,id,true);if(!i.getStatus().equals("IN_PROGRESS")) throw bad("This interview is complete.");
        var list=answers.findByInterviewIdOrderByPosition(id);
        InterviewAnswer q=list.stream().filter(a->a.getId().equals(input.answerId())).findFirst().orElseThrow(()->bad("Question does not belong to this interview."));
        if(q.getScore()!=null) throw new ApiException(HttpStatus.CONFLICT,"This answer was already submitted. Refresh to see the saved evaluation.");
        if(!q.getId().equals(list.getLast().getId())) throw bad("Answer the current question first.");
        EvaluationProvider evaluator=i.getMode().equals("AI")?ai:practice;
        var evaluation=evaluator.evaluate(i,q,input.answer().trim());
        q.setUserAnswer(input.answer().trim());q.setScore(evaluation.score());q.setAnsweredAt(Instant.now());
        try { q.setEvaluationJson(json.writeValueAsString(evaluation)); } catch(Exception e) { throw new IllegalStateException(e); }
        return view(i);
    }
    @Transactional public Map<String,Object> finish(String email,Long id) {
        Interview i=owned(email,id,true);
        if(i.getStatus().equals("COMPLETED")) return reportData(i);
        var list=answers.findByInterviewIdOrderByPosition(id);
        if(list.size()!=i.getNumberOfQuestions() || list.stream().anyMatch(a->a.getScore()==null)) throw bad("Answer all questions before finishing.");
        i.setOverallScore(Views.round(list.stream().mapToDouble(InterviewAnswer::getScore).average().orElse(0)*10));
        Map<String,Double> topics=topicScores(list);
        var weakest=topics.entrySet().stream().sorted(Map.Entry.comparingByValue()).map(Map.Entry::getKey).toList();
        String plan;
        if(i.getMode().equals("AI")) plan=ai.recommend(map("jobRole",i.getJobRole(),"topicScores",topics,"answers",list.stream().map(a->map("topic",a.getTopic(),"evaluation",evaluation(a))).toList()));
        else {
            StringBuilder s=new StringBuilder("Practice plan based on keyword coverage (not an AI assessment).\n");
            for(int d=0;d<3;d++) s.append("Day ").append(d+1).append(": Review ").append(weakest.get(d%weakest.size())).append(". Write a clear explanation and a practical example.\n");
            plan=s.append("Day 4: Take another mock interview and compare your answers with the references.").toString();
        }
        Recommendation r=new Recommendation();r.setInterview(i);r.setRecommendationText(plan);recommendations.save(r);
        i.setStatus("COMPLETED");i.setEndTime(Instant.now());return reportData(i);
    }
    @Transactional(readOnly=true) public Map<String,Object> report(String email,Long id) { return reportData(owned(email,id,false)); }
    @Transactional(readOnly=true) public Map<String,Object> adminReport(Long id) {
        return reportData(interviews.findById(id).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Interview not found.")));
    }
    private Object evaluation(InterviewAnswer a) {
        if(a.getEvaluationJson()==null) return null;
        try { return json.readTree(a.getEvaluationJson()); } catch(Exception e) { throw new IllegalStateException(e); }
    }
    private Map<String,Object> answerView(InterviewAnswer a) {
        return map("id",a.getId(),"position",a.getPosition(),"questionText",a.getQuestionText(),"topic",a.getTopic(),"category",a.getCategory(),
            "source",a.getSource(),"userAnswer",a.getUserAnswer(),"evaluation",evaluation(a),"answeredAt",a.getAnsweredAt());
    }
    public Map<String,Object> summary(Interview i) {
        return map("id",i.getId(),"candidateName",i.getUser().getName(),"userId",i.getUser().getId(),"jobRole",i.getJobRole(),"interviewType",i.getInterviewType(),
            "difficulty",i.getDifficulty(),"numberOfQuestions",i.getNumberOfQuestions(),"status",i.getStatus(),"mode",i.getMode(),
            "overallScore",i.getOverallScore(),"startTime",i.getStartTime(),"endTime",i.getEndTime());
    }
    private Map<String,Object> view(Interview i) {
        var out=summary(i);var list=answers.findByInterviewIdOrderByPosition(i.getId());out.put("answers",list.stream().map(this::answerView).toList());
        out.put("answeredCount",list.stream().filter(a->a.getScore()!=null).count());return out;
    }
    public Map<String,Double> topicScores(List<InterviewAnswer> list) {
        Map<String,List<Double>> grouped=new TreeMap<>();
        list.stream().filter(a->a.getScore()!=null).forEach(a->grouped.computeIfAbsent(a.getTopic(),k->new ArrayList<>()).add(a.getScore()));
        Map<String,Double> result=new LinkedHashMap<>();grouped.forEach((k,v)->result.put(k,Views.round(v.stream().mapToDouble(Double::doubleValue).average().orElse(0)*10)));return result;
    }
    private Map<String,Object> reportData(Interview i) {
        if(!i.getStatus().equals("COMPLETED")) throw bad("Finish this interview to view its report.");
        var list=answers.findByInterviewIdOrderByPosition(i.getId());var result=view(i);var topics=topicScores(list);
        result.put("topicScores",topics);result.put("correctAnswers",list.stream().filter(a->a.getScore()>=7).count());
        result.put("averageAnswerScore",Views.round(i.getOverallScore()/10));
        result.put("performanceLevel",i.getOverallScore()>=85?"Excellent":i.getOverallScore()>=70?"Good":i.getOverallScore()>=50?"Average":"Needs Improvement");
        result.put("strengths",topics.entrySet().stream().filter(e->e.getValue()>=70).map(Map.Entry::getKey).toList());
        result.put("weaknesses",topics.entrySet().stream().filter(e->e.getValue()<70).map(Map.Entry::getKey).toList());
        for(String dimension:List.of("technicalKnowledge","communication","accuracy")) {
            var values=list.stream().map(a->(com.fasterxml.jackson.databind.JsonNode)evaluation(a)).filter(n->n.hasNonNull(dimension)).mapToDouble(n->n.path(dimension).asDouble()).toArray();
            result.put(dimension,values.length==0?null:Views.round(Arrays.stream(values).average().orElse(0)*10));
        }
        result.put("recommendation",recommendations.findByInterviewId(i.getId()).map(Recommendation::getRecommendationText).orElse(""));return result;
    }
    @Transactional(readOnly=true) public List<Map<String,Object>> history(String email) {
        return interviews.findByUserIdOrderByCreatedAtDesc(users.require(email).getId()).stream().map(this::summary).toList();
    }
    @Transactional(readOnly=true) public List<Map<String,Object>> plans(String email) {
        return interviews.findByUserIdOrderByCreatedAtDesc(users.require(email).getId()).stream().filter(i->i.getStatus().equals("COMPLETED"))
            .map(i->map("interviewId",i.getId(),"jobRole",i.getJobRole(),"mode",i.getMode(),"createdAt",i.getEndTime(),
                "text",recommendations.findByInterviewId(i.getId()).map(Recommendation::getRecommendationText).orElse(""))).toList();
    }
    private ApiException bad(String message) { return new ApiException(HttpStatus.BAD_REQUEST,message); }
}
