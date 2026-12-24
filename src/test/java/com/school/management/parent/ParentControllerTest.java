package com.school.management.parent;

import com.jayway.jsonpath.JsonPath;
import com.school.management.school.entity.School;
import com.school.management.school.repository.SchoolRepository;
import com.school.management.student.entity.Gender;
import com.school.management.student.entity.Student;
import com.school.management.student.repository.StudentRepository;
import com.school.management.user.entity.Role;
import com.school.management.user.entity.UserAccount;
import com.school.management.user.repository.UserAccountRepository;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ParentControllerTest {

    static final String NEW_PARENT = "{\"email\":\"Sara@Test.com\",\"relation\":\"MOTHER\",\"fullName\":\"Sara\",\"password\":\"Secret@123\"}";
    static final String ONLY_EMAIL = "{\"email\":\"sara@test.com\",\"relation\":\"MOTHER\"}";

    @Autowired MockMvc mockMvc;
    @Autowired SchoolRepository schoolRepository;
    @Autowired UserAccountRepository userAccountRepository;
    @Autowired StudentRepository studentRepository;

    School school;
    Student aisha;
    Student bilal;

    @BeforeEach
    void setUp() {
        school = schoolRepository.save(School.builder().code("PA01").name("Parent School").build());
        aisha = newStudent(school, "Aisha", "A001");
        bilal = newStudent(school, "Bilal", "A002");
    }

    Student newStudent(School school, String name, String admissionNo) {
        UserAccount user = userAccountRepository.save(UserAccount.builder().school(school)
                .email(name.toLowerCase() + "@test.com").passwordHash("x").fullName(name).role(Role.STUDENT).build());
        return studentRepository.save(Student.builder().school(school).user(user)
                .admissionNo(admissionNo).dateOfBirth(LocalDate.of(2015, 1, 1)).gender(Gender.FEMALE)
                .guardianName("Guardian").guardianPhone("9999999999").build());
    }

    RequestPostProcessor as(String role, long userId) {
        return jwt().jwt(t -> t.subject(String.valueOf(userId)).claim("role", role).claim("schoolId", school.getId()))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    ResultActions add(Student student, String body, String role) throws Exception {
        return mockMvc.perform(post("/api/schools/{s}/students/{id}/parents", school.getId(), student.getId())
                .with(as(role, 1)).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    long addSaraTo(Student student) throws Exception {
        String body = add(student, NEW_PARENT, "SCHOOL_ADMIN").andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    ResultActions childDashboard(long parentId, Student student) throws Exception {
        return mockMvc.perform(get("/api/schools/{s}/parents/me/children/{id}/dashboard", school.getId(), student.getId())
                .with(as("PARENT", parentId)));
    }

    @Test
    void newParent_canLogIn_andSeesOnlyTheirChild() throws Exception {
        long sara = addSaraTo(aisha);

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"sara@test.com\",\"password\":\"Secret@123\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/schools/{s}/parents/me/children", school.getId()).with(as("PARENT", sara)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].studentId").value(aisha.getId()))
                .andExpect(jsonPath("$[0].fullName").value("Aisha"))
                .andExpect(jsonPath("$[0].relation").value("MOTHER"));

        childDashboard(sara, aisha).andExpect(status().isOk()).andExpect(jsonPath("$.fullName").value("Aisha"));
        childDashboard(sara, bilal).andExpect(status().isNotFound());          // not their child
    }

    @Test
    void secondChild_isLinkedToTheSameAccount() throws Exception {
        long sara = addSaraTo(aisha);
        add(bilal, ONLY_EMAIL, "SCHOOL_ADMIN").andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(sara));

        mockMvc.perform(get("/api/schools/{s}/parents/me/children", school.getId()).with(as("PARENT", sara)))
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void removedParent_canNotSeeTheChildAnyMore_andCanBeLinkedAgain() throws Exception {
        long sara = addSaraTo(aisha);
        mockMvc.perform(delete("/api/schools/{s}/students/{id}/parents/{p}", school.getId(), aisha.getId(), sara)
                .with(as("SCHOOL_ADMIN", 1))).andExpect(status().isNoContent());

        childDashboard(sara, aisha).andExpect(status().isNotFound());
        add(aisha, ONLY_EMAIL, "SCHOOL_ADMIN").andExpect(status().isCreated());
        childDashboard(sara, aisha).andExpect(status().isOk());
    }

    @Test
    void wrongRequests_areRefused() throws Exception {
        add(aisha, ONLY_EMAIL, "SCHOOL_ADMIN").andExpect(status().isBadRequest());                 // new, but no password
        add(aisha, NEW_PARENT.replace("Sara@Test.com", "bilal@test.com"), "SCHOOL_ADMIN")
                .andExpect(status().isConflict());                                                  // a student's email
        addSaraTo(aisha);
        add(aisha, NEW_PARENT, "SCHOOL_ADMIN").andExpect(status().isConflict());                    // linked already
    }

    @Test
    void parentOrStudentOfAnotherSchool_isRefused() throws Exception {
        School other = schoolRepository.save(School.builder().code("PA02").name("Other School").build());
        userAccountRepository.save(UserAccount.builder().school(other).email("sara@test.com")
                .passwordHash("x").fullName("Sara").role(Role.PARENT).build());
        add(aisha, NEW_PARENT, "SCHOOL_ADMIN").andExpect(status().isConflict());
        add(newStudent(other, "Zoya", "Z001"), NEW_PARENT.replace("Sara@Test.com", "new@test.com"), "SCHOOL_ADMIN")
                .andExpect(status().isNotFound());
    }

    @Test
    void onlyTheSchoolAdmin_managesParents() throws Exception {
        add(aisha, NEW_PARENT, "PRINCIPAL").andExpect(status().isForbidden());
        add(aisha, NEW_PARENT, "TEACHER").andExpect(status().isForbidden());
        for (String role : new String[]{"PRINCIPAL", "TEACHER", "PARENT"}) {
            mockMvc.perform(get("/api/schools/{s}/students/{id}/parents", school.getId(), aisha.getId()).with(as(role, 1)))
                    .andExpect(role.equals("PRINCIPAL") ? status().isOk() : status().isForbidden());
        }
    }

    @Test
    void parent_cannotOpenStaffPages() throws Exception {
        long sara = addSaraTo(aisha);
        for (String page : new String[]{"students", "teachers", "users", "students/" + aisha.getId()}) {
            mockMvc.perform(get("/api/schools/{s}/" + page, school.getId()).with(as("PARENT", sara)))
                    .andExpect(status().isForbidden());
        }
    }
}
