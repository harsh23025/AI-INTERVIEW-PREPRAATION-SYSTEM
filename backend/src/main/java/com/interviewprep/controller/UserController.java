package com.interviewprep.controller;
import com.interviewprep.dto.UserResponse;
import com.interviewprep.service.UserService;
import java.security.Principal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
public class UserController {
    private final UserService users;
    public UserController(UserService users) { this.users = users; }

    @PutMapping("/profile")
    public UserResponse update(Principal p, @jakarta.validation.Valid @RequestBody com.interviewprep.dto.ProfileRequest input) {
        return users.update(p.getName(),input);
    }
    @GetMapping("/profile")
    public UserResponse profile(Principal principal) {
        return users.profile(principal.getName());
    }
}
