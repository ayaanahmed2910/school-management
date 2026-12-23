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
class SchoolClassControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired SchoolRepository schoolRepository;

    Long schoolId;

    @BeforeEach
    void setUp() {
        schoolId = schoolRepository.save(
                School.builder().code("CL01").name("Class Test School").build()).getId();
    }

    RequestPostProcessor admin() {
        return jwt().jwt(t -> t.claim("role", "SCHOOL_ADMIN").claim("schoolId", schoolId))
                .authorities(new SimpleGrantedAuthority("ROLE_SCHOOL_ADMIN"));
    }

    ResultActions createClass(String name, int order) throws Exception {
        return mockMvc.perform(post("/api/schools/{id}/classes", schoolId).with(admin())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"" + name + "\",\"displayOrder\":" + order + "}"));
    }

    @Test
    void duplicateClassName_returns409() throws Exception {
        createClass("Class 1", 1).andExpect(status().isCreated());
        createClass("Class 1", 2).andExpect(status().isConflict());
    }

    @Test
    void classesAreListedByDisplayOrder() throws Exception {
        createClass("Class 10", 10).andExpect(status().isCreated());
        createClass("Class 2", 2).andExpect(status().isCreated());
        createClass("Nursery", 0).andExpect(status().isCreated());

        mockMvc.perform(get("/api/schools/{id}/classes", schoolId).with(admin()))
                .andExpect(jsonPath("$[0].name").value("Nursery"))
                .andExpect(jsonPath("$[1].name").value("Class 2"))
                .andExpect(jsonPath("$[2].name").value("Class 10"));
    }
}
