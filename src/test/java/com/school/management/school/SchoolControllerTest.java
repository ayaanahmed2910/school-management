package com.school.management.school;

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
class SchoolControllerTest {

    @Autowired MockMvc mockMvc;

    RequestPostProcessor superAdmin() {
        return jwt().jwt(t -> t.claim("role", "SUPER_ADMIN"))
                .authorities(new SimpleGrantedAuthority("ROLE_SUPER_ADMIN"));
    }

    RequestPostProcessor schoolAdmin() {
        return jwt().jwt(t -> t.claim("role", "SCHOOL_ADMIN").claim("schoolId", 1L))
                .authorities(new SimpleGrantedAuthority("ROLE_SCHOOL_ADMIN"));
    }

    @Test
    void superAdminCreatesSchool_returns201() throws Exception {
        mockMvc.perform(post("/api/schools").with(superAdmin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"DPS01\",\"name\":\"Delhi Public School\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("DPS01"));
    }

    @Test
    void duplicateSchoolCode_returns409() throws Exception {
        String body = "{\"code\":\"DUP01\",\"name\":\"First\"}";
        mockMvc.perform(post("/api/schools").with(superAdmin())
                .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/schools").with(superAdmin())
                .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict());
    }

    @Test
    void schoolAdminCannotCreateSchool_returns403() throws Exception {
        mockMvc.perform(post("/api/schools").with(schoolAdmin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"X01\",\"name\":\"X\"}"))
                .andExpect(status().isForbidden());
    }
}
