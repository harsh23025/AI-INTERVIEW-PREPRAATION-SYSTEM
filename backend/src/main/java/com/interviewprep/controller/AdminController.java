package com.interviewprep.controller;
import com.interviewprep.dto.*;
import com.interviewprep.model.*;
import com.interviewprep.service.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.*;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/admin")
public class AdminController {
    private final AdminService service;private final InterviewService interviews;
    public AdminController(AdminService service,InterviewService interviews) { this.service=service;this.interviews=interviews; }
    public record ActiveRequest(@NotNull Boolean active) { }
    public record CatalogRequest(@NotBlank String kind,@NotBlank @Size(max=100) String name) { }
    @GetMapping("/dashboard") public Map<String,Object> dashboard() { return service.dashboard(); }
    @GetMapping("/users") public List<UserResponse> users() { return service.users(); }
    @PatchMapping("/users/{id}") public UserResponse active(@PathVariable Long id,@Valid @RequestBody ActiveRequest input) { return service.active(id,input.active()); }
    @DeleteMapping("/users/{id}") public void delete(@PathVariable Long id) { service.delete(id); }
    @GetMapping("/interviews") public List<Map<String,Object>> interviews() { return service.interviews(); }
    @GetMapping("/interviews/{id}/report") public Map<String,Object> report(@PathVariable Long id) { return interviews.adminReport(id); }
    @GetMapping("/questions") public List<Question> questions() { return service.questions(); }
    @PostMapping("/questions") public Question add(@Valid @RequestBody QuestionRequest input) { return service.saveQuestion(null,input); }
    @PutMapping("/questions/{id}") public Question edit(@PathVariable Long id,@Valid @RequestBody QuestionRequest input) { return service.saveQuestion(id,input); }
    @DeleteMapping("/questions/{id}") public void deleteQuestion(@PathVariable Long id) { service.deleteQuestion(id); }
    @PostMapping("/catalog") public CatalogEntry catalog(@Valid @RequestBody CatalogRequest input) { return service.addCatalog(input.kind(),input.name()); }
}
