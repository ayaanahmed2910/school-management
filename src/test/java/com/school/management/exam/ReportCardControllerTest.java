package com.school.management.exam;

import com.school.management.academic.entity.AcademicYear;
import com.school.management.academic.entity.GradeScale;
import com.school.management.academic.entity.SchoolClass;
import com.school.management.academic.entity.Subject;
import com.school.management.academic.repository.AcademicYearRepository;
import com.school.management.academic.repository.GradeScaleRepository;
import com.school.management.academic.repository.SchoolClassRepository;
import com.school.management.academic.repository.SubjectRepository;
import com.school.management.enrollment.entity.Enrollment;
import com.school.management.enrollment.repository.EnrollmentRepository;
import com.school.management.exam.entity.Exam;
import com.school.management.exam.entity.ExamSubject;
import com.school.management.exam.entity.Mark;
import com.school.management.exam.repository.ExamRepository;
import com.school.management.exam.repository.MarkRepository;
import com.school.management.parent.entity.ParentStudent;
import com.school.management.parent.entity.Relation;
import com.school.management.parent.repository.ParentStudentRepository;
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
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ReportCardControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired SchoolRepository schoolRepository;
    @Autowired SchoolClassRepository schoolClassRepository;
    @Autowired AcademicYearRepository academicYearRepository;
    @Autowired SubjectRepository subjectRepository;
    @Autowired GradeScaleRepository gradeScaleRepository;
    @Autowired UserAccountRepository userAccountRepository;
    @Autowired ParentStudentRepository parentStudentRepository;
    @Autowired StudentRepository studentRepository;
    @Autowired EnrollmentRepository enrollmentRepository;
    @Autowired ExamRepository examRepository;
    @Autowired MarkRepository markRepository;

    School school;
    Exam exam;
    ExamSubject mathsPaper;
    ExamSubject englishPaper;
    Enrollment enrollment;
    UserAccount studentUser;

    @BeforeEach
    void setUp() {
        school = schoolRepository.save(School.builder().code("RC01").name("Report School").build());
        SchoolClass schoolClass = schoolClassRepository.save(SchoolClass.builder()
                .school(school).name("Class 5").displayOrder(5).build());
        AcademicYear year = academicYearRepository.save(AcademicYear.builder().school(school).name("2026-27")
                .startDate(LocalDate.of(2026, 4, 1)).endDate(LocalDate.of(2027, 3, 31)).build());

        // grade scale: A from 80, B from 60, C from 40, F from 0
        for (String[] g : new String[][]{{"A", "80"}, {"B", "60"}, {"C", "40"}, {"F", "0"}}) {
            gradeScaleRepository.save(GradeScale.builder().school(school).grade(g[0]).minPercent(new BigDecimal(g[1])).build());
        }

        Subject maths = subjectRepository.save(Subject.builder().school(school).code("MATH").name("Maths").build());
        Subject english = subjectRepository.save(Subject.builder().school(school).code("ENG").name("English").build());
        exam = Exam.builder().school(school).schoolClass(schoolClass).academicYear(year)
                .name("Mid-Term").startDate(LocalDate.of(2026, 9, 15)).build();
        exam.addSubject(maths, new BigDecimal("100"), new BigDecimal("35"));
        exam.addSubject(english, new BigDecimal("100"), new BigDecimal("35"));
        exam.setPublishedAt(Instant.now());          // students and parents see only published results
        examRepository.save(exam);
        mathsPaper = exam.getSubjects().get(0);
        englishPaper = exam.getSubjects().get(1);

        studentUser = userAccountRepository.save(UserAccount.builder().school(school)
                .email("aisha@test.com").passwordHash("x").fullName("Aisha").role(Role.STUDENT).build());
        Student student = studentRepository.save(Student.builder().school(school).user(studentUser)
                .admissionNo("A001").dateOfBirth(LocalDate.of(2015, 1, 1)).gender(Gender.FEMALE)
                .guardianName("Parent").guardianPhone("9999999999").build());
        enrollment = enrollmentRepository.save(Enrollment.builder().school(school).student(student)
                .schoolClass(schoolClass).academicYear(year).rollNo(1).build());
    }

    // put a mark straight into the database (enteredBy can be any user in test data)
    void giveMarks(ExamSubject paper, String marks) {
        markRepository.save(Mark.builder().school(school).examSubject(paper).enrollment(enrollment)
                .marksObtained(new BigDecimal(marks)).absent(false).enteredBy(studentUser).build());
    }

    RequestPostProcessor as(String role, Long userId) {
        return jwt().jwt(t -> t.subject(userId.toString()).claim("role", role).claim("schoolId", school.getId()))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    ResultActions getCard(RequestPostProcessor who) throws Exception {
        return mockMvc.perform(get("/api/schools/{s}/exams/{e}/report-cards/{en}",
                school.getId(), exam.getId(), enrollment.getId()).with(who));
    }

    @Test
    void allPassed_showsGradeAndPass() throws Exception {
        giveMarks(mathsPaper, "90");
        giveMarks(englishPaper, "70");          // 160 / 200 = 80% -> A

        getCard(as("SCHOOL_ADMIN", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studentName").value("Aisha"))
                .andExpect(jsonPath("$.subjects.length()").value(2))
                .andExpect(jsonPath("$.grade").value("A"))
                .andExpect(jsonPath("$.result").value("PASS"));
    }

    @Test
    void failedOneSubject_resultIsFail() throws Exception {
        giveMarks(mathsPaper, "90");
        giveMarks(englishPaper, "20");          // 110 / 200 = 55% -> C, but English failed

        getCard(as("SCHOOL_ADMIN", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.grade").value("C"))
                .andExpect(jsonPath("$.result").value("FAIL"))
                .andExpect(jsonPath("$.subjects[0].subjectName").value("English"))   // sorted A to Z
                .andExpect(jsonPath("$.subjects[0].status").value("FAIL"));
    }

    @Test
    void missingMarks_resultIsIncomplete() throws Exception {
        giveMarks(mathsPaper, "90");            // English not entered yet

        getCard(as("SCHOOL_ADMIN", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result").value("INCOMPLETE"));
    }

    @Test
    void studentSeesOwnCard_butNotSomeoneElses() throws Exception {
        getCard(as("STUDENT", studentUser.getId())).andExpect(status().isOk());

        UserAccount otherStudent = userAccountRepository.save(UserAccount.builder().school(school)
                .email("bilal@test.com").passwordHash("x").fullName("Bilal").role(Role.STUDENT).build());
        getCard(as("STUDENT", otherStudent.getId())).andExpect(status().isForbidden());
    }

    @Test
    void parentSeesTheCardOfTheirChild_butNotOfOthers() throws Exception {
        UserAccount parent = userAccountRepository.save(UserAccount.builder().school(school)
                .email("sara@test.com").passwordHash("x").fullName("Sara").role(Role.PARENT).build());
        getCard(as("PARENT", parent.getId())).andExpect(status().isForbidden());      // not linked

        parentStudentRepository.save(ParentStudent.builder().school(school).parent(parent)
                .student(enrollment.getStudent()).relation(Relation.MOTHER).build());
        getCard(as("PARENT", parent.getId())).andExpect(status().isOk());
    }
}
