package com.school.management.student;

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

    // the id and version of a student that was just created
    Integer[] idAndVersion(ResultActions created) throws Exception {
        String json = created.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return new Integer[]{JsonPath.read(json, "$.id"), JsonPath.read(json, "$.version")};
    }

    ResultActions update(Integer id, Integer version, String email, String admissionNo, RequestPostProcessor user) throws Exception {
        return mockMvc.perform(put("/api/schools/{sid}/students/{id}", schoolId, id).with(user)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"%s","fullName":"New Name","admissionNo":"%s","dateOfBirth":"2015-06-11",
                         "gender":"MALE","guardianName":"New Guardian","guardianPhone":"9000000001","version":%d}
                        """.formatted(email, admissionNo, version)));
    }

    @Test
    void update_changesProfileAndLogin() throws Exception {
        Integer[] saved = idAndVersion(createStudent("old@test.com", "NO1"));

        update(saved[0], saved[1], "New@test.com", "NO9", as("SCHOOL_ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("New Name"))
                .andExpect(jsonPath("$.admissionNo").value("NO9"))
                .andExpect(jsonPath("$.guardianPhone").value("9000000001"))
                .andExpect(jsonPath("$.version").value(org.hamcrest.Matchers.greaterThan(saved[1])));

        // the new email works with the old password
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"new@test.com\",\"password\":\"Student@123\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void update_keepingEmailAndNumber_isAllowed() throws Exception {
        Integer[] saved = idAndVersion(createStudent("same@test.com", "NO1"));
        update(saved[0], saved[1], "same@test.com", "NO1", as("SCHOOL_ADMIN")).andExpect(status().isOk());
    }

    @Test
    void update_withAnOldVersion_returns409() throws Exception {
        Integer[] saved = idAndVersion(createStudent("a@test.com", "NO1"));
        update(saved[0], saved[1], "a@test.com", "NO1", as("SCHOOL_ADMIN")).andExpect(status().isOk());
        update(saved[0], saved[1], "b@test.com", "NO1", as("SCHOOL_ADMIN")).andExpect(status().isConflict());
    }

    @Test
    void update_toAnEmailOrNumberInUse_returns409() throws Exception {
        createStudent("taken@test.com", "NO1");
        Integer[] saved = idAndVersion(createStudent("free@test.com", "NO2"));
        update(saved[0], saved[1], "taken@test.com", "NO2", as("SCHOOL_ADMIN")).andExpect(status().isConflict());
        update(saved[0], saved[1], "free@test.com", "NO1", as("SCHOOL_ADMIN")).andExpect(status().isConflict());
    }

    @Test
    void update_byATeacher_returns403() throws Exception {
        Integer[] saved = idAndVersion(createStudent("x@test.com", "NO1"));
        update(saved[0], saved[1], "x@test.com", "NO1", as("TEACHER")).andExpect(status().isForbidden());
    }

    @Test
    void update_inAnotherSchool_returns404() throws Exception {
        Integer[] saved = idAndVersion(createStudent("y@test.com", "NO1"));
        schoolId = schoolRepository.save(School.builder().code("OT01").name("Other").build()).getId();
        update(saved[0], saved[1], "y@test.com", "NO1", as("SCHOOL_ADMIN")).andExpect(status().isNotFound());
    }
}
