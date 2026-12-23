package com.school.management.academic;

import com.school.management.academic.entity.AcademicYear;
import com.school.management.academic.repository.AcademicYearRepository;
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

import java.time.LocalDate;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class TermControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired SchoolRepository schoolRepository;
    @Autowired AcademicYearRepository academicYearRepository;

    Long schoolId;
    Long yearId;

    @BeforeEach
    void setUp() {
        School school = schoolRepository.save(School.builder().code("TM01").name("Term School").build());
        schoolId = school.getId();
        yearId = academicYearRepository.save(AcademicYear.builder().school(school).name("2026-27")
                .startDate(LocalDate.of(2026, 4, 1)).endDate(LocalDate.of(2027, 3, 31)).build()).getId();
    }

    RequestPostProcessor admin() {
        return jwt().jwt(t -> t.claim("role", "SCHOOL_ADMIN").claim("schoolId", schoolId))
                .authorities(new SimpleGrantedAuthority("ROLE_SCHOOL_ADMIN"));
    }

    ResultActions createTerm(String name, String start, String end) throws Exception {
        return mockMvc.perform(post("/api/schools/{s}/academic-years/{y}/terms", schoolId, yearId)
                .with(admin())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"" + name + "\",\"startDate\":\"" + start
                        + "\",\"endDate\":\"" + end + "\"}"));
    }

    @Test
    void createTerm_returns201() throws Exception {
        createTerm("Term 1", "2026-04-01", "2026-07-31").andExpect(status().isCreated());
    }

    @Test
    void termOutsideYear_returns400() throws Exception {
        createTerm("Term X", "2026-01-01", "2026-05-31").andExpect(status().isBadRequest());
    }

    @Test
    void overlappingTerms_returns400() throws Exception {
        createTerm("Term 1", "2026-04-01", "2026-07-31").andExpect(status().isCreated());
        createTerm("Term 2", "2026-07-15", "2026-11-30").andExpect(status().isBadRequest());
    }
}
