package com.school.management.assignment;

import com.school.management.academic.entity.AcademicYear;
import com.school.management.academic.entity.SchoolClass;
import com.school.management.academic.entity.Subject;
import com.school.management.academic.repository.AcademicYearRepository;
import com.school.management.academic.repository.SchoolClassRepository;
import com.school.management.academic.repository.SubjectRepository;
import com.school.management.school.entity.School;
import com.school.management.school.repository.SchoolRepository;
import com.school.management.teacher.entity.Teacher;
import com.school.management.teacher.repository.TeacherRepository;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AssignmentControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired SchoolRepository schoolRepository;
    @Autowired SchoolClassRepository schoolClassRepository;
    @Autowired AcademicYearRepository academicYearRepository;
    @Autowired SubjectRepository subjectRepository;
    @Autowired UserAccountRepository userAccountRepository;
    @Autowired TeacherRepository teacherRepository;

    School school;
    Long classId;
    Long yearId;
    Long subjectId;

    @BeforeEach
    void setUp() {
        school = schoolRepository.save(School.builder().code("AS01").name("Assign School").build());
        classId = schoolClassRepository.save(SchoolClass.builder()
                .school(school).name("Class 5").displayOrder(5).build()).getId();
        yearId = academicYearRepository.save(AcademicYear.builder().school(school).name("2026-27")
                .startDate(LocalDate.of(2026, 4, 1)).endDate(LocalDate.of(2027, 3, 31)).build()).getId();
        subjectId = subjectRepository.save(Subject.builder()
                .school(school).code("MATH").name("Maths").build()).getId();
    }

    // helper: make a teacher directly in the database
    Long newTeacher(School inSchool, String name, String employeeNo) {
        UserAccount user = userAccountRepository.save(UserAccount.builder().school(inSchool)
                .email(employeeNo.toLowerCase() + "@test.com").passwordHash("x")
                .fullName(name).role(Role.TEACHER).build());
        return teacherRepository.save(Teacher.builder().school(inSchool).user(user)
                .employeeNo(employeeNo).phone("9999999999")
                .joiningDate(LocalDate.of(2020, 6, 1)).build()).getId();
    }

    RequestPostProcessor admin() {
        return jwt().jwt(t -> t.claim("role", "SCHOOL_ADMIN").claim("schoolId", school.getId()))
                .authorities(new SimpleGrantedAuthority("ROLE_SCHOOL_ADMIN"));
    }

    ResultActions makeClassTeacher(Long teacherId) throws Exception {
        return mockMvc.perform(post("/api/schools/{id}/class-teachers", school.getId()).with(admin())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"teacherId\":%d,\"schoolClassId\":%d,\"academicYearId\":%d}"
                        .formatted(teacherId, classId, yearId)));
    }

    ResultActions assignMaths(Long teacherId) throws Exception {
        return mockMvc.perform(post("/api/schools/{id}/teaching-assignments", school.getId()).with(admin())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"teacherId\":%d,\"schoolClassId\":%d,\"subjectId\":%d,\"academicYearId\":%d}"
                        .formatted(teacherId, classId, subjectId, yearId)));
    }

    @Test
    void classTeacherIsAssigned() throws Exception {
        makeClassTeacher(newTeacher(school, "Mr Khan", "T001"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.teacherName").value("Mr Khan"))
                .andExpect(jsonPath("$.className").value("Class 5"));
    }

    @Test
    void secondClassTeacherForSameClass_returns409() throws Exception {
        makeClassTeacher(newTeacher(school, "Mr Khan", "T001")).andExpect(status().isCreated());
        makeClassTeacher(newTeacher(school, "Ms Rao", "T002")).andExpect(status().isConflict());
    }

    @Test
    void sameSubjectTwiceInOneClass_returns409() throws Exception {
        assignMaths(newTeacher(school, "Mr Khan", "T001"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.subjectName").value("Maths"));
        assignMaths(newTeacher(school, "Ms Rao", "T002")).andExpect(status().isConflict());
    }

    @Test
    void teacherFromAnotherSchool_returns404() throws Exception {
        School other = schoolRepository.save(School.builder().code("AS02").name("Other").build());
        makeClassTeacher(newTeacher(other, "Stranger", "X001")).andExpect(status().isNotFound());
    }
}
