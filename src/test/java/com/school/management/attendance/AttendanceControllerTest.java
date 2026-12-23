package com.school.management.attendance;

import com.school.management.academic.entity.AcademicYear;
import com.school.management.academic.entity.SchoolClass;
import com.school.management.academic.repository.AcademicYearRepository;
import com.school.management.academic.repository.SchoolClassRepository;
import com.school.management.assignment.entity.ClassTeacher;
import com.school.management.assignment.repository.ClassTeacherRepository;
import com.school.management.enrollment.entity.Enrollment;
import com.school.management.enrollment.repository.EnrollmentRepository;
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

import java.time.LocalDate;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AttendanceControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired SchoolRepository schoolRepository;
    @Autowired SchoolClassRepository schoolClassRepository;
    @Autowired AcademicYearRepository academicYearRepository;
    @Autowired UserAccountRepository userAccountRepository;
    @Autowired TeacherRepository teacherRepository;
    @Autowired ClassTeacherRepository classTeacherRepository;
    @Autowired StudentRepository studentRepository;
    @Autowired EnrollmentRepository enrollmentRepository;

    final LocalDate today = LocalDate.now();
    School school;
    Long classId;
    Long yearId;
    Long enrollmentId;
    Long classTeacherUserId;
    Long otherTeacherUserId;

    @BeforeEach
    void setUp() {
        school = schoolRepository.save(School.builder().code("AT01").name("Attendance School").build());
        SchoolClass schoolClass = schoolClassRepository.save(SchoolClass.builder()
                .school(school).name("Class 5").displayOrder(5).build());
        // a year around today, so the test works on any date
        AcademicYear year = academicYearRepository.save(AcademicYear.builder().school(school).name("This Year")
                .startDate(today.minusMonths(6)).endDate(today.plusMonths(6)).build());
        classId = schoolClass.getId();
        yearId = year.getId();

        Teacher classTeacher = newTeacher("Mr Khan", "T001");
        classTeacherUserId = classTeacher.getUser().getId();
        otherTeacherUserId = newTeacher("Ms Rao", "T002").getUser().getId();
        classTeacherRepository.save(ClassTeacher.builder().school(school).schoolClass(schoolClass)
                .academicYear(year).teacher(classTeacher).build());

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

    // a token for a teacher; "subject" = their user id
    RequestPostProcessor teacher(Long userId) {
        return jwt().jwt(t -> t.subject(userId.toString()).claim("role", "TEACHER").claim("schoolId", school.getId()))
                .authorities(new SimpleGrantedAuthority("ROLE_TEACHER"));
    }

    ResultActions save(Long userId, LocalDate date, String status) throws Exception {
        return mockMvc.perform(put("/api/schools/{id}/attendance", school.getId()).with(teacher(userId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"schoolClassId":%d,"academicYearId":%d,"date":"%s",
                         "entries":[{"enrollmentId":%d,"status":"%s"}]}
                        """.formatted(classId, yearId, date, enrollmentId, status)));
    }

    @Test
    void classTeacherMarksAttendance_andSheetShowsIt() throws Exception {
        save(classTeacherUserId, today, "ABSENT").andExpect(status().isOk());

        mockMvc.perform(get("/api/schools/{id}/attendance", school.getId()).with(teacher(classTeacherUserId))
                        .param("classId", classId.toString()).param("yearId", yearId.toString())
                        .param("date", today.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].studentName").value("Aisha"))
                .andExpect(jsonPath("$[0].status").value("ABSENT"));
    }

    @Test
    void savingAgainSameDay_updatesInsteadOfDuplicating() throws Exception {
        save(classTeacherUserId, today, "ABSENT").andExpect(status().isOk());
        save(classTeacherUserId, today, "PRESENT").andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].status").value("PRESENT"));
    }

    @Test
    void otherTeacher_returns403() throws Exception {
        save(otherTeacherUserId, today, "PRESENT").andExpect(status().isForbidden());
    }

    @Test
    void futureDate_returns400() throws Exception {
        save(classTeacherUserId, today.plusDays(1), "PRESENT").andExpect(status().isBadRequest());
    }

    @Test
    void summaryCountsDaysAndPercent() throws Exception {
        save(classTeacherUserId, today.minusDays(2), "PRESENT");
        save(classTeacherUserId, today.minusDays(1), "LATE");
        save(classTeacherUserId, today, "ABSENT");

        mockMvc.perform(get("/api/schools/{id}/attendance/summary", school.getId()).with(teacher(classTeacherUserId))
                        .param("classId", classId.toString()).param("yearId", yearId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].present").value(1))
                .andExpect(jsonPath("$[0].late").value(1))
                .andExpect(jsonPath("$[0].absent").value(1))
                .andExpect(jsonPath("$[0].totalDays").value(3))
                .andExpect(jsonPath("$[0].percent").value(66.7));   // 2 of 3 days
    }

    @Test
    void summaryRespectsDateRange() throws Exception {
        save(classTeacherUserId, today.minusDays(1), "PRESENT");
        save(classTeacherUserId, today, "ABSENT");

        // only today -> 1 day, absent -> 0%
        mockMvc.perform(get("/api/schools/{id}/attendance/summary", school.getId()).with(teacher(classTeacherUserId))
                        .param("classId", classId.toString()).param("yearId", yearId.toString())
                        .param("from", today.toString()).param("to", today.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].totalDays").value(1))
                .andExpect(jsonPath("$[0].percent").value(0.0));
    }
}
