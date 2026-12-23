package com.school.management.student;

import com.school.management.academic.entity.AcademicYear;
import com.school.management.academic.entity.SchoolClass;
import com.school.management.academic.entity.Subject;
import com.school.management.academic.entity.Term;
import com.school.management.academic.repository.AcademicYearRepository;
import com.school.management.academic.repository.SchoolClassRepository;
import com.school.management.academic.repository.SubjectRepository;
import com.school.management.academic.repository.TermRepository;
import com.school.management.attendance.entity.Attendance;
import com.school.management.attendance.entity.AttendanceStatus;
import com.school.management.attendance.repository.AttendanceRepository;
import com.school.management.enrollment.entity.Enrollment;
import com.school.management.enrollment.repository.EnrollmentRepository;
import com.school.management.exam.entity.Exam;
import com.school.management.exam.repository.ExamRepository;
import com.school.management.fee.entity.FeeInvoice;
import com.school.management.fee.repository.FeeInvoiceRepository;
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
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class StudentDashboardControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired SchoolRepository schoolRepository;
    @Autowired SchoolClassRepository schoolClassRepository;
    @Autowired AcademicYearRepository academicYearRepository;
    @Autowired TermRepository termRepository;
    @Autowired SubjectRepository subjectRepository;
    @Autowired UserAccountRepository userAccountRepository;
    @Autowired StudentRepository studentRepository;
    @Autowired EnrollmentRepository enrollmentRepository;
    @Autowired AttendanceRepository attendanceRepository;
    @Autowired ExamRepository examRepository;
    @Autowired FeeInvoiceRepository feeInvoiceRepository;

    School school;
    SchoolClass schoolClass;
    AcademicYear year;
    Term term;

    @BeforeEach
    void setUp() {
        school = schoolRepository.save(School.builder().code("SD01").name("Dashboard School").build());
        schoolClass = schoolClassRepository.save(SchoolClass.builder()
                .school(school).name("Class 5").displayOrder(5).build());
        year = AcademicYear.builder().school(school).name("2026-27")
                .startDate(LocalDate.of(2026, 4, 1)).endDate(LocalDate.of(2027, 3, 31)).build();
        year.setCurrent(true);
        academicYearRepository.save(year);
        term = termRepository.save(Term.builder().school(school).academicYear(year).name("Term 1")
                .startDate(LocalDate.of(2026, 4, 1)).endDate(LocalDate.of(2026, 9, 30)).build());

        Subject maths = subjectRepository.save(Subject.builder().school(school).code("MATH").name("Maths").build());
        Exam exam = Exam.builder().school(school).schoolClass(schoolClass).academicYear(year)
                .name("Mid-Term").startDate(LocalDate.of(2026, 9, 15)).build();
        exam.addSubject(maths, new BigDecimal("100"), new BigDecimal("35"));
        examRepository.save(exam);
    }

    Student newStudent(String name, String admissionNo) {
        UserAccount user = userAccountRepository.save(UserAccount.builder().school(school)
                .email(admissionNo.toLowerCase() + "@test.com").passwordHash("x")
                .fullName(name).role(Role.STUDENT).build());
        return studentRepository.save(Student.builder().school(school).user(user)
                .admissionNo(admissionNo).dateOfBirth(LocalDate.of(2015, 1, 1)).gender(Gender.FEMALE)
                .guardianName("Parent").guardianPhone("9999999999").build());
    }

    // puts the student in Class 5, with one day of attendance and one bill
    void enroll(Student student, int rollNo, AttendanceStatus status, String billAmount) {
        Enrollment enrollment = enrollmentRepository.save(Enrollment.builder().school(school).student(student)
                .schoolClass(schoolClass).academicYear(year).rollNo(rollNo).build());
        attendanceRepository.save(Attendance.builder().school(school).enrollment(enrollment)
                .attendanceDate(LocalDate.of(2026, 6, 10)).status(status).markedBy(student.getUser()).build());
        feeInvoiceRepository.save(FeeInvoice.builder().school(school).enrollment(enrollment).term(term)
                .feeType("Tuition").amount(new BigDecimal(billAmount)).dueDate(LocalDate.of(2026, 4, 15)).build());
    }

    // log in as this user and open the dashboard of this school
    ResultActions dashboard(Student student, String role, Long schoolId) throws Exception {
        return mockMvc.perform(get("/api/schools/{id}/students/me/dashboard", schoolId)
                .with(jwt().jwt(t -> t.subject(student.getUser().getId().toString())
                                .claim("role", role).claim("schoolId", school.getId()))
                        .authorities(new SimpleGrantedAuthority("ROLE_" + role))));
    }

    @Test
    void studentSeesOnlyTheirOwnData() throws Exception {
        Student aisha = newStudent("Aisha", "A001");
        Student bilal = newStudent("Bilal", "A002");
        enroll(aisha, 1, AttendanceStatus.PRESENT, "5000");
        enroll(bilal, 2, AttendanceStatus.ABSENT, "7000");

        dashboard(bilal, "STUDENT", school.getId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Bilal"))
                .andExpect(jsonPath("$.enrollment.className").value("Class 5"))
                .andExpect(jsonPath("$.enrollment.rollNo").value(2))
                .andExpect(jsonPath("$.attendance.studentName").value("Bilal"))
                .andExpect(jsonPath("$.attendance.absent").value(1))
                .andExpect(jsonPath("$.exams.length()").value(1))
                .andExpect(jsonPath("$.bills.length()").value(1))
                .andExpect(jsonPath("$.bills[0].amount").value(7000));
    }

    @Test
    void studentWithoutAClass_getsEmptyLists() throws Exception {
        dashboard(newStudent("Aisha", "A001"), "STUDENT", school.getId())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Aisha"))
                .andExpect(jsonPath("$.enrollment").isEmpty())
                .andExpect(jsonPath("$.attendance").isEmpty())
                .andExpect(jsonPath("$.exams").isEmpty())
                .andExpect(jsonPath("$.bills").isEmpty());
    }

    @Test
    void teacherCannotUseIt_returns403() throws Exception {
        dashboard(newStudent("Aisha", "A001"), "TEACHER", school.getId()).andExpect(status().isForbidden());
    }

    @Test
    void anotherSchool_returns403() throws Exception {
        School other = schoolRepository.save(School.builder().code("SD02").name("Other School").build());
        dashboard(newStudent("Aisha", "A001"), "STUDENT", other.getId()).andExpect(status().isForbidden());
    }

    @Test
    void noToken_returns401() throws Exception {
        mockMvc.perform(get("/api/schools/{id}/students/me/dashboard", school.getId()))
                .andExpect(status().isUnauthorized());
    }
}
