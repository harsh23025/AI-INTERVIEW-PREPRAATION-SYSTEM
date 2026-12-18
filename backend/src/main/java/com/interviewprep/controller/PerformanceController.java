package com.interviewprep.controller;
import com.interviewprep.service.*;
import com.interviewprep.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;
import java.util.*;
@RestController @RequestMapping("/api")
public class PerformanceController {
    private final PerformanceService performance;private final InterviewService interviews;
    public PerformanceController(PerformanceService performance,InterviewService interviews) { this.performance=performance;this.interviews=interviews; }
    @GetMapping("/performance/dashboard") public Map<String,Object> dashboard(Principal p,@RequestParam(defaultValue="PRACTICE") String mode) {
        if(!List.of("PRACTICE","AI").contains(mode)) throw new ApiException(HttpStatus.BAD_REQUEST,"Mode must be PRACTICE or AI.");
        return performance.dashboard(p.getName(),mode);
    }
    @GetMapping("/recommendations") public List<Map<String,Object>> plans(Principal p) { return interviews.plans(p.getName()); }
}
