package com.school.management.teacher;

import com.school.management.school.entity.School;
import com.school.management.school.repository.SchoolRepository;
import com.jayway.jsonpath.JsonPath;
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

    // the id and version of a teacher that was just created
    Integer[] idAndVersion(ResultActions created) throws Exception {
        String json = created.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return new Integer[]{JsonPath.read(json, "$.id"), JsonPath.read(json, "$.version")};
    }

    ResultActions update(Integer id, Integer version, String email, String employeeNo, RequestPostProcessor user) throws Exception {
        return mockMvc.perform(put("/api/schools/{sid}/teachers/{id}", schoolId, id).with(user)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","fullName":"New Name","employeeNo":"%s","phone":"9000000001",
                         "joiningDate":"2026-06-02","version":%d}
                        """.formatted(email, employeeNo, version)));
    }

    @Test
    void update_changesProfileAndLogin() throws Exception {
        Integer[] saved = idAndVersion(createTeacher("old@test.com", "NO1"));

        update(saved[0], saved[1], "New@test.com", "NO9", admin())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("New Name"))
                .andExpect(jsonPath("$.employeeNo").value("NO9"))
                .andExpect(jsonPath("$.phone").value("9000000001"))
                .andExpect(jsonPath("$.version").value(org.hamcrest.Matchers.greaterThan(saved[1])));

        // the new email works with the old password
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"new@test.com\",\"password\":\"Teacher@123\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void update_keepingEmailAndNumber_isAllowed() throws Exception {
        Integer[] saved = idAndVersion(createTeacher("same@test.com", "NO1"));
        update(saved[0], saved[1], "same@test.com", "NO1", admin()).andExpect(status().isOk());
    }

    @Test
    void update_withAnOldVersion_returns409() throws Exception {
        Integer[] saved = idAndVersion(createTeacher("a@test.com", "NO1"));
        update(saved[0], saved[1], "a@test.com", "NO1", admin()).andExpect(status().isOk());
        update(saved[0], saved[1], "b@test.com", "NO1", admin()).andExpect(status().isConflict());
    }

    @Test
    void update_toAnEmailOrNumberInUse_returns409() throws Exception {
        createTeacher("taken@test.com", "NO1");
        Integer[] saved = idAndVersion(createTeacher("free@test.com", "NO2"));
        update(saved[0], saved[1], "taken@test.com", "NO2", admin()).andExpect(status().isConflict());
        update(saved[0], saved[1], "free@test.com", "NO1", admin()).andExpect(status().isConflict());
    }

    @Test
    void update_byATeacher_returns403() throws Exception {
        Integer[] saved = idAndVersion(createTeacher("x@test.com", "NO1"));
        update(saved[0], saved[1], "x@test.com", "NO1", jwt().jwt(t -> t.claim("role", "TEACHER").claim("schoolId", schoolId))
                .authorities(new SimpleGrantedAuthority("ROLE_TEACHER"))).andExpect(status().isForbidden());
    }

    @Test
    void update_inAnotherSchool_returns404() throws Exception {
        Integer[] saved = idAndVersion(createTeacher("y@test.com", "NO1"));
        schoolId = schoolRepository.save(School.builder().code("OT01").name("Other").build()).getId();
        update(saved[0], saved[1], "y@test.com", "NO1", admin()).andExpect(status().isNotFound());
    }
}
