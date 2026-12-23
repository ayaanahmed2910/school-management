package com.school.management.exam;

import com.school.management.academic.entity.AcademicYear;
import com.school.management.academic.entity.SchoolClass;
import com.school.management.academic.entity.Subject;
import com.school.management.academic.repository.AcademicYearRepository;
import com.school.management.academic.repository.SchoolClassRepository;
import com.school.management.academic.repository.SubjectRepository;
import com.school.management.assignment.entity.TeachingAssignment;
import com.school.management.assignment.repository.TeachingAssignmentRepository;
import com.school.management.enrollment.entity.Enrollment;
import com.school.management.enrollment.repository.EnrollmentRepository;
import com.school.management.exam.entity.Exam;
import com.school.management.exam.repository.ExamRepository;
import com.school.management.school.entity.School;
import com.school.management.school.repository.SchoolRepository;
import com.school.management.student.entity.Gender;
import com.school.management.student.entity.Student;
import com.school.management.student.repository.StudentRepository;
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

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class MarkControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired SchoolRepository schoolRepository;
    @Autowired SchoolClassRepository schoolClassRepository;
    @Autowired AcademicYearRepository academicYearRepository;
    @Autowired SubjectRepository subjectRepository;
    @Autowired UserAccountRepository userAccountRepository;
    @Autowired TeacherRepository teacherRepository;
    @Autowired TeachingAssignmentRepository teachingAssignmentRepository;
    @Autowired StudentRepository studentRepository;
    @Autowired EnrollmentRepository enrollmentRepository;
    @Autowired ExamRepository examRepository;

    School school;
    Long examId;
    Long paperId;          // the exam_subject id (Maths paper)
    Long enrollmentId;
    Long mathsTeacherUserId;
    Long otherTeacherUserId;

    @BeforeEach
    void setUp() {
        school = schoolRepository.save(School.builder().code("MK01").name("Marks School").build());
        SchoolClass schoolClass = schoolClassRepository.save(SchoolClass.builder()
                .school(school).name("Class 5").displayOrder(5).build());
        AcademicYear year = academicYearRepository.save(AcademicYear.builder().school(school).name("2026-27")
                .startDate(LocalDate.of(2026, 4, 1)).endDate(LocalDate.of(2027, 3, 31)).build());
        Subject maths = subjectRepository.save(Subject.builder().school(school).code("MATH").name("Maths").build());

        // exam "Mid-Term" with one paper: Maths out of 100, pass 35
        Exam exam = Exam.builder().school(school).schoolClass(schoolClass).academicYear(year)
                .name("Mid-Term").startDate(LocalDate.of(2026, 9, 15)).build();
        exam.addSubject(maths, new BigDecimal("100"), new BigDecimal("35"));
        examRepository.save(exam);
        examId = exam.getId();
        paperId = exam.getSubjects().get(0).getId();

        Teacher mathsTeacher = newTeacher("Mr Khan", "T001");
        mathsTeacherUserId = mathsTeacher.getUser().getId();
        otherTeacherUserId = newTeacher("Ms Rao", "T002").getUser().getId();
        teachingAssignmentRepository.save(TeachingAssignment.builder().school(school).teacher(mathsTeacher)
                .schoolClass(schoolClass).subject(maths).academicYear(year).build());

        UserAccount studentUser = userAccountRepository.save(UserAccount.builder().school(school)
                .email("aisha@test.com").passwordHash("x").fullName("Aisha").role(Role.STUDENT).build());
        Student student = studentRepository.save(Student.builder().school(school).user(studentUser)
                .admissionNo("A001").dateOfBirth(LocalDate.of(2015, 1, 1)).gender(Gender.FEMALE)
                .guardianName("Parent").guardianPhone("9999999999").build());
        enrollmentId = enrollmentRepository.save(Enrollment.builder().school(school).student(student)
                .schoolClass(schoolClass).academicYear(year).rollNo(1).build()).getId();
    }

    Teacher newTeacher(String name, String employeeNo) {
        UserAccount user = userAccountRepository.save(UserAccount.builder().school(school)
                .email(employeeNo.toLowerCase() + "@test.com").passwordHash("x")
                .fullName(name).role(Role.TEACHER).build());
        return teacherRepository.save(Teacher.builder().school(school).user(user)
                .employeeNo(employeeNo).phone("9999999999").joiningDate(LocalDate.of(2020, 6, 1)).build());
    }

    RequestPostProcessor teacher(Long userId) {
        return jwt().jwt(t -> t.subject(userId.toString()).claim("role", "TEACHER").claim("schoolId", school.getId()))
                .authorities(new SimpleGrantedAuthority("ROLE_TEACHER"));
    }

    // entryJson is one line, e.g. "marksObtained":72,"absent":false
    ResultActions saveMarks(Long userId, String entryJson) throws Exception {
        return mockMvc.perform(put("/api/schools/{s}/exams/{e}/subjects/{p}/marks", school.getId(), examId, paperId)
                .with(teacher(userId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"entries\":[{\"enrollmentId\":%d,%s}]}".formatted(enrollmentId, entryJson)));
    }

    @Test
    void mathsTeacherEntersMarks_andStudentPasses() throws Exception {
        saveMarks(mathsTeacherUserId, "\"marksObtained\":72,\"absent\":false")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].studentName").value("Aisha"))
                .andExpect(jsonPath("$[0].passed").value(true));
    }

    @Test
    void marksMoreThanMax_returns400() throws Exception {
        saveMarks(mathsTeacherUserId, "\"marksObtained\":101,\"absent\":false")
                .andExpect(status().isBadRequest());
    }

    @Test
    void teacherWhoDoesNotTeachMaths_returns403() throws Exception {
        saveMarks(otherTeacherUserId, "\"marksObtained\":50,\"absent\":false")
                .andExpect(status().isForbidden());
    }

    @Test
    void absentStudent_hasNoMarksAndFails() throws Exception {
        saveMarks(mathsTeacherUserId, "\"absent\":true")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].absent").value(true))
                .andExpect(jsonPath("$[0].passed").value(false));
    }
}
