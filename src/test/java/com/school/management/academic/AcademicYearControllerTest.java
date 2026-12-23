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

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AcademicYearControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired SchoolRepository schoolRepository;

    Long schoolId;

    @BeforeEach
    void setUp() {
        schoolId = schoolRepository.save(
                School.builder().code("AY01").name("Year Test School").build()).getId();
    }

    RequestPostProcessor admin() {
        return jwt().jwt(t -> t.claim("role", "SCHOOL_ADMIN").claim("schoolId", schoolId))
                .authorities(new SimpleGrantedAuthority("ROLE_SCHOOL_ADMIN"));
    }

    Long createYear(String name, String start, String end) throws Exception {
        String json = mockMvc.perform(post("/api/schools/{id}/academic-years", schoolId).with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + name + "\",\"startDate\":\"" + start
                                + "\",\"endDate\":\"" + end + "\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return Long.valueOf(json.replaceAll(".*\"id\":(\\d+).*", "$1"));   // read the id
    }

    @Test
    void createYear_returns201() throws Exception {
        createYear("2026-27", "2026-04-01", "2027-03-31");
    }

    @Test
    void endBeforeStart_returns400() throws Exception {
        mockMvc.perform(post("/api/schools/{id}/academic-years", schoolId).with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Bad\",\"startDate\":\"2027-03-31\",\"endDate\":\"2026-04-01\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void onlyOneYearIsCurrent() throws Exception {
        Long first = createYear("2025-26", "2025-04-01", "2026-03-31");
        Long second = createYear("2026-27", "2026-04-01", "2027-03-31");

        mockMvc.perform(post("/api/schools/{id}/academic-years/{y}/make-current", schoolId, first).with(admin()))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/schools/{id}/academic-years/{y}/make-current", schoolId, second).with(admin()))
                .andExpect(status().isOk());

        // now only the second one should be current
        mockMvc.perform(get("/api/schools/{id}/academic-years", schoolId).with(admin()))
                .andExpect(jsonPath("$[?(@.current == true)]", hasSize(1)))
                .andExpect(jsonPath("$[?(@.current == true)].name").value("2026-27"));
    }
}
