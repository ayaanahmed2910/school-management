package com.school.management.academic;

import
        com.school.management.school.entity.School;
import com.school.management.school.repository.SchoolRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest          // start the whole app
@AutoConfigureMockMvc    // a fake browser for sending requests
@ActiveProfiles("test")  // use the school_test database
@Transactional           // undo all database changes after each test

class SubjectControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired SchoolRepository schoolRepository;

    Long schoolId;

    @BeforeEach  // runs before every test: make a school to work with
    void setUp() {
        School school = schoolRepository.save(
                School.builder().code("TEST01").name("Test School").build());
        schoolId = school.getId();
    }

    @Test
    void createSubject_returns201() throws Exception {
        mockMvc.perform(post("/api/schools/{id}/subjects", schoolId)
                        .with(as("SCHOOL_ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"MATH\",\"name\":\"Mathematics\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("MATH"));
    }

    @Test
    void duplicateCode_returns409() throws Exception {
        String body = "{\"code\":\"ENG\",\"name\":\"English\"}";
        mockMvc.perform(post("/api/schools/{id}/subjects", schoolId)

                        .with(as("SCHOOL_ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/schools/{id}/subjects", schoolId)
                        .with(as("SCHOOL_ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict());

    }

    // a deleted subject is only hidden, so its code must be free to use again
    @Test
    void codeOfDeletedSubject_canBeUsedAgain() throws Exception {
        String body = "{\"code\":\"SCI\",\"name\":\"Science\"}";
        String created = mockMvc.perform(post("/api/schools/{id}/subjects", schoolId)
                        .with(as("SCHOOL_ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Number subjectId = com.jayway.jsonpath.JsonPath.read(created, "$.id");

        mockMvc.perform(delete("/api/schools/{id}/subjects/{sid}", schoolId, subjectId)
                        .with(as("SCHOOL_ADMIN")))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/schools/{id}/subjects", schoolId)
                        .with(as("SCHOOL_ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
    }

    @Test
    void missingSubject_returns404() throws Exception {
        mockMvc.perform(get("/api/schools/{id}/subjects/{sid}", schoolId, 999999)
                        .with(as("SCHOOL_ADMIN")))
                .andExpect(status().isNotFound());
    }

    @Test
    void blankFields_returns400() throws Exception {
        mockMvc.perform(post("/api/schools/{id}/subjects", schoolId)
                        .with(as("SCHOOL_ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.code").exists());
    }
    // a fake token like the real one: role + schoolId inside
    RequestPostProcessor as(String role) {
        return jwt()
                .jwt(token -> token.claim("role", role).claim("schoolId", schoolId))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @Test
    void noToken_returns401() throws Exception {
        mockMvc.perform(get("/api/schools/{id}/subjects", schoolId))

                .andExpect(status().isUnauthorized());
    }

    @Test
    void studentCannotCreateSubject_returns403() throws Exception {
        mockMvc.perform(post("/api/schools/{id}/subjects", schoolId)
                        .with(as("STUDENT"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"ART\",\"name\":\"Art\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminOfAnotherSchool_returns403() throws Exception {
        School other = schoolRepository.save(
                School.builder().code("OTHER01").name("Other School").build());

        // our admin (token says schoolId = our school) tries the OTHER school
        mockMvc.perform(get("/api/schools/{id}/subjects", other.getId())
                        .with(as("SCHOOL_ADMIN")))
                .andExpect(status().isForbidden());
    }
}
