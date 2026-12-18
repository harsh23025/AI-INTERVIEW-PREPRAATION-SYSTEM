package com.interviewprep.config;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.interviewprep.model.*;
import com.interviewprep.repository.*;
import com.interviewprep.service.UserService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
@Component
public class DataSeeder implements CommandLineRunner {
    private final QuestionRepository questions;private final CatalogEntryRepository catalog;private final UserRepository users;
    private final PasswordEncoder encoder;private final ObjectMapper json;private final String adminEmail,adminPassword;
    public DataSeeder(QuestionRepository questions,CatalogEntryRepository catalog,UserRepository users,PasswordEncoder encoder,ObjectMapper json,
        @Value("${app.admin-email:}") String adminEmail,@Value("${app.admin-password:}") String adminPassword) {
        this.questions=questions;this.catalog=catalog;this.users=users;this.encoder=encoder;this.json=json;this.adminEmail=adminEmail;this.adminPassword=adminPassword;
    }
    @Override @Transactional public void run(String... args) throws Exception {
        if(catalog.count()==0) {
            for(String name:List.of("Java Developer","Frontend Developer","Backend Developer","Full Stack Developer","Python Developer","Software Engineer",
                "Data Analyst","Data Scientist","Machine Learning Engineer","HR","General Placement Interview")) add("ROLE",name);
            for(String name:List.of("Technical Interview","HR Interview","Behavioral Interview","Resume-Based Interview","Mixed Interview")) add("CATEGORY",name);
        }
        if(questions.count()==0) {
            try(var stream=new ClassPathResource("seed/questions.json").getInputStream()) {
                for(var node:json.readTree(stream)) {
                    Question q=new Question();q.setQuestionText(node.path("question").asText());q.setExpectedAnswer(node.path("answer").asText());q.setKeyPoints(node.path("points").asText());
                    q.setJobRole(node.path("role").asText());q.setCategory(node.path("category").asText());q.setDifficulty(node.path("difficulty").asText());q.setTopic(node.path("topic").asText());questions.save(q);
                }
            }
        }
        if(!adminEmail.isBlank() && !adminPassword.isBlank()) {
            String email=UserService.normalizeEmail(adminEmail);
            var existing=users.findByEmail(email);
            if(existing.isPresent() && !existing.get().getRole().equals("ADMIN")) throw new IllegalStateException("Admin email already belongs to a student. Use a separate admin email.");
            if(existing.isEmpty()) {
                if(!email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+") || adminPassword.length()<8) throw new IllegalStateException("Use a valid admin email and a password of at least 8 characters.");
                UserService.validatePasswordBytes(adminPassword);User admin=new User("Administrator",email,encoder.encode(adminPassword));admin.setRole("ADMIN");users.save(admin);
            }
        }
    }
    private void add(String kind,String name) { CatalogEntry e=new CatalogEntry();e.setKind(kind);e.setName(name);catalog.save(e); }
}
