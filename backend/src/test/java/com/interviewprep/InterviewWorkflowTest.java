package com.interviewprep;

import com.fasterxml.jackson.databind.*;
import com.interviewprep.model.*;
import com.interviewprep.repository.*;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.font.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.*;
import java.io.ByteArrayOutputStream;
import java.util.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties="spring.datasource.url=jdbc:h2:mem:workflow_test;MODE=MySQL;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc @ActiveProfiles("test")
class InterviewWorkflowTest {
    @Autowired MockMvc mvc; @Autowired ObjectMapper json; @Autowired UserRepository users;
    @Autowired InterviewRepository interviews; @Autowired InterviewAnswerRepository answers;
    @Autowired RecommendationRepository plans; @Autowired ResumeRepository resumes;
    @Autowired QuestionRepository questions; @Autowired PasswordEncoder encoder;
    private static final String EMAIL="owner@example.com", OTHER="other@example.com", ADMIN="admin@example.com";
    @BeforeEach void reset() {
        plans.deleteAll();answers.deleteAll();interviews.deleteAll();resumes.deleteAll();users.deleteAll();
        users.save(new User("Owner Student",EMAIL,encoder.encode("TestPassword123!")));
        users.save(new User("Other Student",OTHER,encoder.encode("TestPassword123!")));
        User admin=new User("Admin",ADMIN,encoder.encode("TestPassword123!"));admin.setRole("ADMIN");users.save(admin);
    }
    private JsonNode node(MvcResult result) throws Exception { return json.readTree(result.getResponse().getContentAsString()); }
    private JsonNode start(String category,int count) throws Exception {
        return node(mvc.perform(post("/api/interviews/start").with(user(EMAIL)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(Map.of("jobRole","Java Developer","interviewType",category,"difficulty","Medium","numberOfQuestions",count,"useAi",false,"followUps",false))))
            .andExpect(status().isOk()).andReturn());
    }
    private JsonNode complete(String category,int count) throws Exception {
        JsonNode current=start(category,count);long id=current.path("id").asLong();Set<String> texts=new HashSet<>();
        for(int n=0;n<count;n++) {
            var q=current.path("answers").get(n);assertThat(texts.add(q.path("questionText").asText())).isTrue();
            assertThat(q.has("expectedAnswer")).isFalse();assertThat(q.has("keyPoints")).isFalse();assertThat(q.path("evaluation").isNull()).isTrue();
            var stored=answers.findById(q.path("id").asLong()).orElseThrow();
            String answer=n%2==0?stored.getKeyPoints().replace('|',' '):"I am still learning this topic.";
            current=node(mvc.perform(post("/api/interviews/"+id+"/answer").with(user(EMAIL)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("answerId",stored.getId(),"answer",answer)))).andExpect(status().isOk()).andReturn());
            if(n+1<count)current=node(mvc.perform(post("/api/interviews/"+id+"/next-question").with(user(EMAIL)).with(csrf())).andExpect(status().isOk()).andReturn());
        }
        return node(mvc.perform(post("/api/interviews/"+id+"/finish").with(user(EMAIL)).with(csrf())).andExpect(status().isOk()).andReturn());
    }
    @Test void completeInterviewProducesPersistentAccurateReportHistoryAndPlan() throws Exception {
        var report=complete("Technical Interview",5);long id=report.path("id").asLong();
        assertThat(report.path("overallScore").asDouble()).isEqualTo(60);
        assertThat(report.path("averageAnswerScore").asDouble()).isEqualTo(6);
        assertThat(report.path("correctAnswers").asInt()).isEqualTo(3);
        assertThat(report.path("communication").isNull()).isTrue();assertThat(report.path("recommendation").asText()).contains("Day 4");
        mvc.perform(get("/api/interviews/"+id+"/report").with(user(EMAIL))).andExpect(status().isOk()).andExpect(jsonPath("overallScore").value(60));
        mvc.perform(get("/api/interviews/history").with(user(EMAIL))).andExpect(jsonPath("$[0].status").value("COMPLETED"));
        mvc.perform(get("/api/performance/dashboard").with(user(EMAIL))).andExpect(jsonPath("totalInterviews").value(1)).andExpect(jsonPath("questionsAttempted").value(5));
        mvc.perform(get("/api/performance/dashboard?mode=AI").with(user(EMAIL))).andExpect(jsonPath("totalInterviews").value(0));
        mvc.perform(get("/api/recommendations").with(user(EMAIL))).andExpect(jsonPath("$[0].text").isNotEmpty());
        mvc.perform(post("/api/interviews/"+id+"/finish").with(user(EMAIL)).with(csrf())).andExpect(status().isOk());
        assertThat(plans.count()).isEqualTo(1);
    }
    @Test void twentyQuestionMixedInterviewDoesNotRepeatQuestions() throws Exception { assertThat(complete("Mixed Interview",20).path("answers").size()).isEqualTo(20); }
    @Test void ownershipEarlyFinishAndDuplicateSubmissionsAreEnforced() throws Exception {
        var current=start("Technical Interview",5);long id=current.path("id").asLong(),answerId=current.path("answers").get(0).path("id").asLong();
        mvc.perform(get("/api/interviews/"+id).with(user(OTHER))).andExpect(status().isNotFound());
        mvc.perform(post("/api/interviews/"+id+"/next-question").with(user(OTHER)).with(csrf())).andExpect(status().isNotFound());
        mvc.perform(post("/api/interviews/"+id+"/finish").with(user(EMAIL)).with(csrf())).andExpect(status().isBadRequest());
        mvc.perform(get("/api/interviews/"+id+"/report").with(user(EMAIL))).andExpect(status().isBadRequest());
        mvc.perform(post("/api/interviews/"+id+"/next-question").with(user(EMAIL)).with(csrf())).andExpect(jsonPath("answers.length()").value(1));
        String content=json.writeValueAsString(Map.of("answerId",answerId,"answer","A sample answer."));
        mvc.perform(post("/api/interviews/"+id+"/answer").with(user(EMAIL)).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(content.replace("A sample answer."," "))).andExpect(status().isBadRequest());
        mvc.perform(post("/api/interviews/"+id+"/answer").with(user(EMAIL)).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(content)).andExpect(status().isOk());
        mvc.perform(post("/api/interviews/"+id+"/answer").with(user(EMAIL)).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(content)).andExpect(status().isConflict());
    }
    @Test void profileSkillsPersistAndRoleCannotBeInjected() throws Exception {
        String profile="""
            {"name":"Updated Student","phone":"1234567890","targetRole":"Java Developer","experienceLevel":"3+ years","skills":["Java","SQL","java"]}
            """;
        mvc.perform(put("/api/users/profile").with(user(EMAIL)).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(profile))
            .andExpect(status().isOk()).andExpect(jsonPath("skills.length()").value(2));
        mvc.perform(get("/api/users/profile").with(user(EMAIL))).andExpect(jsonPath("name").value("Updated Student")).andExpect(jsonPath("role").value("STUDENT"));
        mvc.perform(put("/api/users/profile").with(user(EMAIL)).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(profile.replace("}",",\"role\":\"ADMIN\"}"))).andExpect(status().isBadRequest());
    }
    private byte[] pdf() throws Exception {
        try(var document=new PDDocument();var out=new ByteArrayOutputStream()) {
            var page=new PDPage();document.addPage(page);
            try(var content=new PDPageContentStream(document,page)) {
                content.beginText();content.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA),12);content.newLineAtOffset(50,700);
                for(String line:List.of("Test Candidate","Skills","Java Spring Boot MySQL","Projects","Student Management System with REST APIs","Education","BSc Computer Science")) {
                    content.showText(line);content.newLineAtOffset(0,-20);
                }content.endText();
            }document.save(out);return out.toByteArray();
        }
    }
    @Test void resumesAreValidatedParsedAndUsedForPersonalQuestions() throws Exception {
        mvc.perform(post("/api/interviews/start").with(user(EMAIL)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
            .content("{\"jobRole\":\"Java Developer\",\"interviewType\":\"Resume-Based Interview\",\"difficulty\":\"Easy\",\"numberOfQuestions\":5,\"useAi\":false,\"followUps\":false}"))
            .andExpect(status().isBadRequest());
        mvc.perform(multipart("/api/resume/upload").file(new MockMultipartFile("file","resume.pdf","application/pdf","fake pdf".getBytes())).with(user(EMAIL)).with(csrf())).andExpect(status().isBadRequest());
        mvc.perform(multipart("/api/resume/upload").file(new MockMultipartFile("file","resume.pdf","application/pdf",pdf())).with(user(EMAIL)).with(csrf()))
            .andExpect(status().isOk()).andExpect(jsonPath("sections.Skills[0]").value("Java Spring Boot MySQL"));
        mvc.perform(get("/api/resume").with(user(OTHER))).andExpect(jsonPath("uploaded").value(false));
        var r=complete("Resume-Based Interview",5);assertThat(r.path("answers").get(0).path("source").asText()).isEqualTo("RESUME_TEMPLATE");
    }
    @Test void adminsCanManageQuestionsAndStudentsCannotAccessAdminApi() throws Exception {
        mvc.perform(get("/api/admin/users").with(user(EMAIL))).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/users").with(user(ADMIN).roles("ADMIN"))).andExpect(status().isOk());
        String body="""
            {"questionText":"Explain a transaction.","expectedAnswer":"Atomic changes commit or roll back together.","keyPoints":"atomic|commit|rollback","category":"Technical Interview","difficulty":"Easy","jobRole":"Java Developer","topic":"Transactions"}
            """;
        var added=node(mvc.perform(post("/api/admin/questions").with(user(ADMIN).roles("ADMIN")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isOk()).andReturn());
        long id=added.path("id").asLong();
        mvc.perform(put("/api/admin/questions/"+id).with(user(ADMIN).roles("ADMIN")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body.replace("Explain a transaction.","Explain transaction rollback."))).andExpect(status().isOk());
        mvc.perform(delete("/api/admin/questions/"+id).with(user(ADMIN).roles("ADMIN")).with(csrf())).andExpect(status().isOk());assertThat(questions.existsById(id)).isFalse();
        mvc.perform(post("/api/admin/catalog").with(user(ADMIN).roles("ADMIN")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"kind\":\"ROLE\",\"name\":\"QA Engineer\"}")).andExpect(status().isOk());
    }
    @Test void deactivationRevokesAccessAndDeletionRemovesDependentData() throws Exception {
        complete("HR Interview",5);long id=users.findByEmail(EMAIL).orElseThrow().getId();
        mvc.perform(patch("/api/admin/users/"+id).with(user(ADMIN).roles("ADMIN")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"active\":false}")).andExpect(status().isOk());
        mvc.perform(get("/api/users/profile").with(user(EMAIL))).andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/admin/users/"+id).with(user(ADMIN).roles("ADMIN")).with(csrf())).andExpect(status().isOk());
        assertThat(interviews.count()).isZero();assertThat(answers.count()).isZero();assertThat(plans.count()).isZero();
        mvc.perform(delete("/api/admin/users/"+users.findByEmail(ADMIN).orElseThrow().getId()).with(user(ADMIN).roles("ADMIN")).with(csrf())).andExpect(status().isBadRequest());
    }
}
