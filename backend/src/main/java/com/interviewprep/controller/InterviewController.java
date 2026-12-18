package com.interviewprep.controller;
import com.interviewprep.dto.*;
import com.interviewprep.service.*;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.*;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/interviews")
public class InterviewController {
    private final InterviewService service;
    public InterviewController(InterviewService service) { this.service=service; }
    @GetMapping("/options") public Map<String,Object> options() { return service.options(); }
    @PostMapping("/start") public Map<String,Object> start(Principal p,@Valid @RequestBody InterviewRequest input) { return service.start(p.getName(),input); }
    @GetMapping("/history") public List<Map<String,Object>> history(Principal p) { return service.history(p.getName()); }
    @GetMapping("/{id}") public Map<String,Object> get(Principal p,@PathVariable Long id) { return service.get(p.getName(),id); }
    @PostMapping("/{id}/answer") public Map<String,Object> answer(Principal p,@PathVariable Long id,@Valid @RequestBody AnswerRequest input) { return service.answer(p.getName(),id,input); }
    @PostMapping("/{id}/next-question") public Map<String,Object> next(Principal p,@PathVariable Long id) { return service.next(p.getName(),id); }
    @PostMapping("/{id}/finish") public Map<String,Object> finish(Principal p,@PathVariable Long id) { return service.finish(p.getName(),id); }
    @GetMapping("/{id}/report") public Map<String,Object> report(Principal p,@PathVariable Long id) { return service.report(p.getName(),id); }
}
