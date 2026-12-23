package com.school.management.academic;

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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class GradeScaleControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired SchoolRepository schoolRepository;

    Long schoolId;

    @BeforeEach
    void setUp() throws Exception {
        schoolId = schoolRepository.save(
                School.builder().code("GS01").name("Grade Test School").build()).getId();
        addGrade("A+", "90");
        addGrade("A", "80");
        addGrade("B", "70");
        addGrade("F", "0");
    }

    RequestPostProcessor admin() {
        return jwt().jwt(t -> t.claim("role", "SCHOOL_ADMIN").claim("schoolId", schoolId))
                .authorities(new SimpleGrantedAuthority("ROLE_SCHOOL_ADMIN"));
    }

    void addGrade(String grade, String min) throws Exception {
        mockMvc.perform(post("/api/schools/{id}/grade-scales", schoolId).with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"grade\":\"" + grade + "\",\"minPercent\":" + min + "}"))
                .andExpect(status().isCreated());
    }

    void expectGrade(String percent, String grade) throws Exception {
        mockMvc.perform(get("/api/schools/{id}/grade-scales/lookup", schoolId).with(admin())
                        .param("percent", percent))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.grade").value(grade));
    }

    @Test
    void lookupFindsTheRightGrade() throws Exception {
        expectGrade("95", "A+");
        expectGrade("90", "A+");     // exactly on the line -> the higher grade
        expectGrade("89.99", "A");   // no gaps!
        expectGrade("72.5", "B");
        expectGrade("12", "F");
    }

    @Test
    void sameStartingPercentTwice_returns409() throws Exception {
        mockMvc.perform(post("/api/schools/{id}/grade-scales", schoolId).with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"grade\":\"B+\",\"minPercent\":80}"))
                .andExpect(status().isConflict());
    }
}
