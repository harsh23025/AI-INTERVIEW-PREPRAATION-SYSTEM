package com.interviewprep.controller;
import com.interviewprep.service.ResumeService;
import java.security.Principal;
import java.util.Map;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
@RestController @RequestMapping("/api/resume")
public class ResumeController {
    private final ResumeService service;
    public ResumeController(ResumeService service) { this.service=service; }
    @PostMapping("/upload") public Map<String,Object> upload(Principal p,@RequestParam("file") MultipartFile file) { return service.upload(p.getName(),file); }
    @GetMapping public Map<String,Object> current(Principal p) { return service.current(p.getName()); }
}
