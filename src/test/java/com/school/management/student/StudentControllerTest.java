package com.school.management.student;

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
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class StudentControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired SchoolRepository schoolRepository;

    Long schoolId;

    @BeforeEach
    void setUp() {
        schoolId = schoolRepository.save(
                School.builder().code("ST01").name("Student Test School").build()).getId();
    }

    RequestPostProcessor as(String role) {
        return jwt().jwt(t -> t.claim("role", role).claim("schoolId", schoolId))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    ResultActions createStudent(String email, String admissionNo) throws Exception {
        return mockMvc.perform(post("/api/schools/{id}/students", schoolId).with(as("SCHOOL_ADMIN"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"Student@123","fullName":"Aisha Khan",
                         "admissionNo":"%s","dateOfBirth":"2015-06-10","gender":"FEMALE",
                         "guardianName":"Imran Khan","guardianPhone":"+91 98765 43210"}
                        """.formatted(email, admissionNo)));
    }

    @Test
    void createStudent_returns201_withNameFromAccount() throws Exception {
        createStudent("aisha@test.com", "ADM001")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fullName").value("Aisha Khan"))
                .andExpect(jsonPath("$.admissionNo").value("ADM001"));
    }

    @Test
    void duplicateAdmissionNo_returns409() throws Exception {
        createStudent("one@test.com", "ADM002").andExpect(status().isCreated());
        createStudent("two@test.com", "ADM002").andExpect(status().isConflict());
    }

    @Test
    void newStudentCanLogIn() throws Exception {
        createStudent("login.kid@test.com", "ADM003").andExpect(status().isCreated());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"login.kid@test.com\",\"password\":\"Student@123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("STUDENT"));
    }

    @Test
    void studentCannotListStudents_returns403() throws Exception {
        mockMvc.perform(get("/api/schools/{id}/students", schoolId).with(as("STUDENT")))
                .andExpect(status().isForbidden());
    }
}
