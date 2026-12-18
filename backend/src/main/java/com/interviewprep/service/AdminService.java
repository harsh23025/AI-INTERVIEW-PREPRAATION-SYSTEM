package com.interviewprep.service;
import com.interviewprep.dto.*;
import com.interviewprep.model.*;
import com.interviewprep.repository.*;
import com.interviewprep.exception.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.util.*;
import static com.interviewprep.service.Views.*;
@Service
public class AdminService {
    private final UserRepository users;private final InterviewRepository interviews;private final InterviewAnswerRepository answers;
    private final ResumeRepository resumes;private final RecommendationRepository recommendations;private final QuestionRepository questions;
    private final CatalogEntryRepository catalog;private final InterviewService service;private final ZoneId zone;
    public AdminService(UserRepository users,InterviewRepository interviews,InterviewAnswerRepository answers,ResumeRepository resumes,
        RecommendationRepository recommendations,QuestionRepository questions,CatalogEntryRepository catalog,InterviewService service,@Value("${app.zone}") String zone) {
        this.users=users;this.interviews=interviews;this.answers=answers;this.resumes=resumes;this.recommendations=recommendations;
        this.questions=questions;this.catalog=catalog;this.service=service;this.zone=ZoneId.of(zone);
    }
    @Transactional(readOnly=true) public List<UserResponse> users() { return users.findAll().stream().map(UserResponse::from).toList(); }
    @Transactional(readOnly=true) public List<Map<String,Object>> interviews() { return interviews.findAllByOrderByCreatedAtDesc().stream().map(service::summary).toList(); }
    @Transactional(readOnly=true) public Map<String,Object> dashboard() {
        var all=interviews.findAllByOrderByCreatedAtDesc();var done=all.stream().filter(i->i.getStatus().equals("COMPLETED")).toList();
        Map<String,Long> roles=new TreeMap<>();all.forEach(i->roles.merge(i.getJobRole(),1L,Long::sum));
        Map<String,Double> modes=new LinkedHashMap<>();for(String mode:List.of("AI","PRACTICE")) {
            var scores=done.stream().filter(i->i.getMode().equals(mode)).mapToDouble(Interview::getOverallScore).toArray();
            modes.put(mode,scores.length==0?null:round(Arrays.stream(scores).average().orElse(0)));
        }
        var recent=users.findAll().stream().sorted(Comparator.comparing(User::getCreatedAt).reversed()).limit(5).map(UserResponse::from).toList();
        return map("totalUsers",users.count(),"totalInterviews",all.size(),"completedInterviews",done.size(),"averageByMode",modes,
            "mostSelectedRole",roles.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse("No interviews yet"),
            "completedToday",done.stream().filter(i->i.getEndTime().atZone(zone).toLocalDate().equals(LocalDate.now(zone))).count(),
            "recentUsers",recent,"recentInterviews",all.stream().limit(5).map(service::summary).toList(),"roleCounts",roles,"zone",zone.toString());
    }
    private User student(Long id) {
        User u=users.findById(id).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"User not found."));
        if(!u.getRole().equals("STUDENT")) throw new ApiException(HttpStatus.BAD_REQUEST,"Admin accounts cannot be changed through student management.");return u;
    }
    @Transactional public UserResponse active(Long id,boolean active) { User u=student(id);u.setActive(active);return UserResponse.from(u); }
    @Transactional public void delete(Long id) {
        User u=student(id);
        for(Interview i:interviews.findByUserIdOrderByCreatedAtDesc(id)) { recommendations.deleteByInterviewId(i.getId());answers.deleteByInterviewId(i.getId());interviews.delete(i); }
        resumes.deleteByUserId(id);u.getSkills().clear();users.delete(u);
    }
    @Transactional(readOnly=true) public List<Question> questions() { return questions.findAll(); }
    @Transactional public Question saveQuestion(Long id,QuestionRequest input) {
        if(!catalog.existsByKindAndName("ROLE",input.jobRole()) || !catalog.existsByKindAndName("CATEGORY",input.category())) throw new ApiException(HttpStatus.BAD_REQUEST,"Select an existing role and category.");
        Question q=id==null?new Question():questions.findById(id).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Question not found."));
        q.setQuestionText(input.questionText().trim());q.setExpectedAnswer(input.expectedAnswer().trim());q.setKeyPoints(input.keyPoints().trim());
        if(Arrays.stream(q.getKeyPoints().split("\\|")).noneMatch(s->!s.isBlank())) throw new ApiException(HttpStatus.BAD_REQUEST,"Supply at least one key point.");
        q.setCategory(input.category());q.setDifficulty(input.difficulty());q.setJobRole(input.jobRole());q.setTopic(input.topic().trim());q.setAiGenerated(false);return questions.save(q);
    }
    @Transactional public void deleteQuestion(Long id) {
        if(!questions.existsById(id)) throw new ApiException(HttpStatus.NOT_FOUND,"Question not found.");questions.deleteById(id);
    }
    @Transactional public CatalogEntry addCatalog(String kind,String name) {
        if(!List.of("ROLE","CATEGORY").contains(kind)) throw new ApiException(HttpStatus.BAD_REQUEST,"Kind must be ROLE or CATEGORY.");
        if(catalog.existsByKindAndName(kind,name.trim())) throw new ApiException(HttpStatus.CONFLICT,"This catalog entry already exists.");
        CatalogEntry e=new CatalogEntry();e.setKind(kind);e.setName(name.trim());return catalog.save(e);
    }
}
