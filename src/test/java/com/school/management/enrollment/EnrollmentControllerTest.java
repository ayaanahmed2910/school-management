package com.school.management.enrollment;

import com.school.management.academic.entity.AcademicYear;
import com.school.management.academic.entity.SchoolClass;
import com.school.management.academic.repository.AcademicYearRepository;
import com.school.management.academic.repository.SchoolClassRepository;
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
class EnrollmentControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired SchoolRepository schoolRepository;
    @Autowired SchoolClassRepository schoolClassRepository;
    @Autowired AcademicYearRepository academicYearRepository;
    @Autowired UserAccountRepository userAccountRepository;
    @Autowired StudentRepository studentRepository;

    School school;
    Long classId;
    Long yearId;

    @BeforeEach
    void setUp() {
        school = schoolRepository.save(School.builder().code("EN01").name("Enroll School").build());
        classId = schoolClassRepository.save(SchoolClass.builder()
                .school(school).name("Class 5").displayOrder(5).build()).getId();
        yearId = academicYearRepository.save(AcademicYear.builder().school(school).name("2026-27")
                .startDate(LocalDate.of(2026, 4, 1)).endDate(LocalDate.of(2027, 3, 31)).build()).getId();
    }

    // helper: make a student directly in the database
    Long newStudent(School inSchool, String name, String admissionNo) {
        UserAccount user = userAccountRepository.save(UserAccount.builder().school(inSchool)
                .email(admissionNo.toLowerCase() + "@test.com").passwordHash("x")
                .fullName(name).role(Role.STUDENT).build());
        return studentRepository.save(Student.builder().school(inSchool).user(user)
                .admissionNo(admissionNo).dateOfBirth(LocalDate.of(2015, 1, 1))
                .gender(Gender.FEMALE).guardianName("Parent").guardianPhone("9999999999")
                .build()).getId();
    }

    RequestPostProcessor admin() {
        return jwt().jwt(t -> t.claim("role", "SCHOOL_ADMIN").claim("schoolId", school.getId()))
                .authorities(new SimpleGrantedAuthority("ROLE_SCHOOL_ADMIN"));
    }

    ResultActions enroll(Long studentId) throws Exception {
        return mockMvc.perform(post("/api/schools/{id}/enrollments", school.getId()).with(admin())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"studentId\":%d,\"schoolClassId\":%d,\"academicYearId\":%d}"
                        .formatted(studentId, classId, yearId)));
    }

    @Test
    void rollNumbersAreGivenAutomatically() throws Exception {
        enroll(newStudent(school, "Aisha", "A001")).andExpect(status().isCreated())
                .andExpect(jsonPath("$.rollNo").value(1));
        enroll(newStudent(school, "Bilal", "A002")).andExpect(status().isCreated())
                .andExpect(jsonPath("$.rollNo").value(2));
    }

    @Test
    void sameStudentTwiceInOneYear_returns409() throws Exception {
        Long studentId = newStudent(school, "Chand", "A003");
        enroll(studentId).andExpect(status().isCreated());
        enroll(studentId).andExpect(status().isConflict());
    }

    @Test
    void studentFromAnotherSchool_returns404() throws Exception {
        School other = schoolRepository.save(School.builder().code("EN02").name("Other").build());
        enroll(newStudent(other, "Hacker Target", "X001")).andExpect(status().isNotFound());
    }

    @Test
    void rosterIsSortedByRollNo() throws Exception {
        enroll(newStudent(school, "Zara", "A010"));
        enroll(newStudent(school, "Yusuf", "A011"));

        mockMvc.perform(get("/api/schools/{id}/enrollments", school.getId()).with(admin())
                        .param("classId", classId.toString()).param("yearId", yearId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].studentName").value("Zara"))
                .andExpect(jsonPath("$[1].rollNo").value(2));
    }
}
