package com.school.management.teacher;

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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class TeacherControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired SchoolRepository schoolRepository;

    Long schoolId;

    @BeforeEach
    void setUp() {
        schoolId = schoolRepository.save(
                School.builder().code("TC01").name("Teacher Test School").build()).getId();
    }

    RequestPostProcessor admin() {
        return jwt().jwt(t -> t.claim("role", "SCHOOL_ADMIN").claim("schoolId", schoolId))
                .authorities(new SimpleGrantedAuthority("ROLE_SCHOOL_ADMIN"));
    }

    ResultActions createTeacher(String email, String employeeNo) throws Exception {
        return mockMvc.perform(post("/api/schools/{id}/teachers", schoolId).with(admin())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","password":"Teacher@123","fullName":"Ravi Sharma",
                         "employeeNo":"%s","phone":"9876543210","joiningDate":"2026-06-01"}
                        """.formatted(email, employeeNo)));
    }

    @Test
    void createTeacher_returns201() throws Exception {
        createTeacher("ravi@test.com", "EMP001")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fullName").value("Ravi Sharma"))
                .andExpect(jsonPath("$.employeeNo").value("EMP001"));
    }

    @Test
    void duplicateEmployeeNo_returns409() throws Exception {
        createTeacher("t1@test.com", "EMP002").andExpect(status().isCreated());
        createTeacher("t2@test.com", "EMP002").andExpect(status().isConflict());
    }

    @Test
    void newTeacherCanLogIn() throws Exception {
        createTeacher("login.teacher@test.com", "EMP003").andExpect(status().isCreated());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"login.teacher@test.com\",\"password\":\"Teacher@123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("TEACHER"));
    }
}
