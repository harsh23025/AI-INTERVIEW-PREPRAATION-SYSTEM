package com.interviewprep;

import com.interviewprep.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthenticationTest {
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired PasswordEncoder encoder;
    private static final String REGISTER = """
        {"name":"Test Student","email":"Student@Example.com","password":"ExamplePass123!"}
        """;
    private static final String LOGIN = """
        {"email":"student@example.com","password":"ExamplePass123!"}
        """;

    @BeforeEach void reset() { users.deleteAll(); }

    private void register() throws Exception {
        mvc.perform(post("/api/auth/register").with(csrf())
            .contentType(MediaType.APPLICATION_JSON).content(REGISTER))
            .andExpect(status().isCreated()).andExpect(jsonPath("passwordHash").doesNotExist())
            .andExpect(jsonPath("email").value("student@example.com"));
    }

    @Test void registrationHashesPasswordAndPreventsDuplicateEmail() throws Exception {
        register();
        var user = users.findByEmail("student@example.com").orElseThrow();
        assertThat(user.getPasswordHash()).startsWith("$2a$");
        assertThat(encoder.matches("ExamplePass123!", user.getPasswordHash())).isTrue();
        mvc.perform(post("/api/auth/register").with(csrf()).contentType(MediaType.APPLICATION_JSON)
            .content(REGISTER.replace("Student@Example.com", "student@example.com")))
            .andExpect(status().isConflict());
    }

    @Test void loginPersistsSessionAndLogoutRemovesAccess() throws Exception {
        register();
        MockHttpSession anonymous = new MockHttpSession();
        String oldId = anonymous.getId();
        var result = mvc.perform(post("/api/auth/login").session(anonymous).with(csrf())
            .contentType(MediaType.APPLICATION_JSON).content(LOGIN))
            .andExpect(status().isOk()).andReturn();
        MockHttpSession session = (MockHttpSession) result.getRequest().getSession(false);
        assertThat(session).isNotNull();
        assertThat(session.getId()).isNotEqualTo(oldId);
        mvc.perform(get("/api/users/profile").session(session)).andExpect(status().isOk())
            .andExpect(jsonPath("name").value("Test Student"))
            .andExpect(jsonPath("password").doesNotExist());
        mvc.perform(get("/dashboard.html").session(session)).andExpect(status().isOk());
        mvc.perform(post("/api/auth/logout").session(session).with(csrf())).andExpect(status().isNoContent());
        assertThat(session.isInvalid()).isTrue();
        mvc.perform(get("/api/users/profile")).andExpect(status().isUnauthorized());
    }

    @Test void wrongPasswordAndUnknownUserAreRejected() throws Exception {
        register();
        for (String body : new String[] {LOGIN.replace("ExamplePass123!", "WrongPass123!"),
                LOGIN.replace("student@example.com", "unknown@example.com")}) {
            mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(body)).andExpect(status().isUnauthorized());
        }
    }

    @Test void csrfRequiredForRegisterLoginAndLogout() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(REGISTER))
            .andExpect(status().isForbidden());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(LOGIN))
            .andExpect(status().isForbidden());
        mvc.perform(post("/api/auth/logout")).andExpect(status().isForbidden());
        mvc.perform(post("/api/auth/register").with(csrf().useInvalidToken())
            .contentType(MediaType.APPLICATION_JSON).content(REGISTER)).andExpect(status().isForbidden());
    }

    @Test void invalidInputAndRoleInjectionAreRejected() throws Exception {
        for (String body : new String[] {
            REGISTER.replace("Test Student", " "),
            REGISTER.replace("Student@Example.com", "not-an-email"),
            REGISTER.replace("ExamplePass123!", "short"),
            REGISTER.replace("ExamplePass123!", "é".repeat(40)),
            REGISTER.replace("}", ",\"role\":\"ADMIN\"}"),
            "{invalid json"
        }) {
            mvc.perform(post("/api/auth/register").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(body)).andExpect(status().isBadRequest());
        }
        assertThat(users.count()).isZero();
    }

    @Test void publicPagesWorkAndPrivatePagesAreProtected() throws Exception {
        for (String page : new String[]{"/", "/login.html", "/register.html", "/about.html", "/assets/app.js"}) {
            mvc.perform(get(page)).andExpect(status().isOk());
        }
        mvc.perform(get("/api/auth/csrf")).andExpect(status().isOk()).andExpect(jsonPath("token").isString());
        mvc.perform(get("/dashboard.html")).andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/login.html"));
        mvc.perform(get("/api/users/profile")).andExpect(status().isUnauthorized());
    }
}
