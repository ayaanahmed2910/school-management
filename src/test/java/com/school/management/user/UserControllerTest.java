package com.school.management.user;

import com.school.management.school.entity.School;
import com.school.management.school.repository.SchoolRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class UserControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired SchoolRepository schoolRepository;

    Long schoolId;

    @BeforeEach
    void setUp() {
        schoolId = schoolRepository.save(
                School.builder().code("UT01").name("User Test School").build()).getId();
    }

    RequestPostProcessor as(String role) {
        return jwt().jwt(t -> {
                    t.claim("role", role);
                    if (!role.equals("SUPER_ADMIN")) t.claim("schoolId", schoolId);
                })
                .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    String user(String email, String role) {
        return "{\"email\":\"" + email + "\",\"fullName\":\"Test Person\","
                + "\"password\":\"Secret@123\",\"role\":\"" + role + "\"}";
    }

    @Test
    void superAdminCreatesSchoolAdmin_returns201_withoutPassword() throws Exception {
        mockMvc.perform(post("/api/schools/{id}/users", schoolId).with(as("SUPER_ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(user("principal@test.com", "SCHOOL_ADMIN")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("SCHOOL_ADMIN"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void schoolAdminCreatesAccountant_returns201() throws Exception {
        mockMvc.perform(post("/api/schools/{id}/users", schoolId).with(as("SCHOOL_ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(user("acc@test.com", "ACCOUNTANT")))
                .andExpect(status().isCreated());
    }

    @Test
    void schoolAdminCannotCreateSchoolAdmin_returns403() throws Exception {
        mockMvc.perform(post("/api/schools/{id}/users", schoolId).with(as("SCHOOL_ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(user("other.admin@test.com", "SCHOOL_ADMIN")))
                .andExpect(status().isForbidden());
    }

    @Test
    void teacherCannotCreateUsers_returns403() throws Exception {
        mockMvc.perform(post("/api/schools/{id}/users", schoolId).with(as("TEACHER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(user("student@test.com", "STUDENT")))
                .andExpect(status().isForbidden());
    }
}
