package com.school.management;

import com.school.management.academic.entity.*;
import com.school.management.academic.repository.*;
import com.school.management.assignment.entity.TeachingAssignment;
import com.school.management.assignment.repository.TeachingAssignmentRepository;
import com.school.management.enrollment.entity.Enrollment;
import com.school.management.enrollment.repository.EnrollmentRepository;
import com.school.management.exam.entity.*;
import com.school.management.exam.repository.*;
import com.school.management.parent.entity.*;
import com.school.management.parent.repository.ParentStudentRepository;
import com.school.management.school.entity.School;
import com.school.management.school.repository.SchoolRepository;
import com.school.management.student.entity.*;
import com.school.management.student.repository.StudentRepository;
import com.school.management.teacher.entity.Teacher;
import com.school.management.teacher.repository.TeacherRepository;
import com.school.management.user.entity.*;
import com.school.management.user.repository.UserAccountRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

// A small school that many tests need: two classes, one teacher, two students, one parent, one exam.
// Emails are "set up", but the mail sender is a fake: nothing leaves the computer.
@SpringBootTest(properties = {"spring.mail.username=school@test.com", "app.mail.only-to="})
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
public abstract class SchoolTest {

    protected static final String PASSWORD = "Secret@123";

    @Autowired protected MockMvc mockMvc;
    @Autowired protected EntityManager entityManager;
    @Autowired protected UserAccountRepository userAccountRepository;
    @Autowired protected ExamRepository examRepository;
    @Autowired protected MarkRepository markRepository;
    @Autowired SchoolRepository schoolRepository;
    @Autowired SchoolClassRepository schoolClassRepository;
    @Autowired AcademicYearRepository academicYearRepository;
    @Autowired SubjectRepository subjectRepository;
    @Autowired GradeScaleRepository gradeScaleRepository;
    @Autowired StudentRepository studentRepository;
    @Autowired EnrollmentRepository enrollmentRepository;
    @Autowired TeacherRepository teacherRepository;
    @Autowired TeachingAssignmentRepository teachingAssignmentRepository;
    @Autowired ParentStudentRepository parentStudentRepository;
    @Autowired PasswordEncoder passwordEncoder;
    @MockitoBean protected JavaMailSender mailSender;

    protected School school;
    protected AcademicYear year;
    protected SchoolClass ownClass;       // the teacher teaches maths here
    protected SchoolClass otherClass;     // and has nothing to do with this one
    protected UserAccount teacher;
    protected UserAccount admin;
    protected UserAccount parent;         // the parent of Aisha
    protected Enrollment aisha;           // in ownClass
    protected Enrollment bilal;           // in otherClass
    protected Exam exam;                  // maths, for ownClass, not published
    protected Exam otherExam;             // maths, for otherClass

    @BeforeEach
    void makeSchool() {
        school = schoolRepository.save(School.builder().code("ST01").name("Test School").build());
        year = AcademicYear.builder().school(school).name("This year")
                .startDate(LocalDate.now().minusMonths(6)).endDate(LocalDate.now().plusMonths(5)).build();
        year.setCurrent(true);
        academicYearRepository.save(year);
        ownClass = schoolClassRepository.save(SchoolClass.builder().school(school).name("Class 5").displayOrder(5).build());
        otherClass = schoolClassRepository.save(SchoolClass.builder().school(school).name("Class 6").displayOrder(6).build());
        Subject maths = subjectRepository.save(Subject.builder().school(school).code("MATH").name("Maths").build());
        gradeScaleRepository.save(GradeScale.builder().school(school).grade("A").minPercent(new BigDecimal("50")).build());
        gradeScaleRepository.save(GradeScale.builder().school(school).grade("F").minPercent(BigDecimal.ZERO).build());

        admin = user("admin", Role.SCHOOL_ADMIN);
        parent = user("sara", Role.PARENT);
        teacher = user("khan", Role.TEACHER);
        Teacher profile = teacherRepository.save(Teacher.builder().school(school).user(teacher)
                .employeeNo("T1").phone("9999999999").joiningDate(LocalDate.of(2020, 1, 1)).build());
        teachingAssignmentRepository.save(TeachingAssignment.builder().school(school).teacher(profile)
                .schoolClass(ownClass).subject(maths).academicYear(year).build());

        aisha = student("aisha", "A1", ownClass);
        bilal = student("bilal", "A2", otherClass);
        parentStudentRepository.save(ParentStudent.builder().school(school).parent(parent)
                .student(aisha.getStudent()).relation(Relation.MOTHER).build());
        exam = exam(maths, ownClass);
        otherExam = exam(maths, otherClass);
        entityManager.flush();
    }

    private UserAccount user(String name, Role role) {
        return userAccountRepository.save(UserAccount.builder().school(school).email(name + "@test.com")
                .passwordHash(passwordEncoder.encode(PASSWORD)).fullName(name).role(role).build());
    }

    private Enrollment student(String name, String admissionNo, SchoolClass schoolClass) {
        Student student = studentRepository.save(Student.builder().school(school).user(user(name, Role.STUDENT))
                .admissionNo(admissionNo).dateOfBirth(LocalDate.of(2015, 1, 1)).gender(Gender.FEMALE)
                .guardianName("Guardian").guardianPhone("9999999999").build());
        return enrollmentRepository.save(Enrollment.builder().school(school).student(student)
                .schoolClass(schoolClass).academicYear(year).rollNo(1).build());
    }

    private Exam exam(Subject subject, SchoolClass schoolClass) {
        Exam exam = Exam.builder().school(school).schoolClass(schoolClass).academicYear(year)
                .name("Mid-Term").startDate(LocalDate.now().minusDays(10)).build();
        exam.addSubject(subject, new BigDecimal("100"), new BigDecimal("35"));
        return examRepository.save(exam);
    }

    protected void giveMarks(Exam exam, Enrollment student, String marks) {
        markRepository.saveAndFlush(Mark.builder().school(school).examSubject(exam.getSubjects().getFirst())
                .enrollment(student).marksObtained(new BigDecimal(marks)).absent(false).enteredBy(admin).build());
    }

    protected RequestPostProcessor as(UserAccount user) {
        return as(user.getRole().name(), user.getId());
    }

    protected RequestPostProcessor as(String role, Long userId) {
        return jwt().jwt(t -> t.subject(userId.toString()).claim("role", role).claim("schoolId", school.getId()))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    // call(get(url("/students")), teacher)
    protected ResultActions call(MockHttpServletRequestBuilder request, UserAccount user) throws Exception {
        return mockMvc.perform(request.with(as(user)).contentType(MediaType.APPLICATION_JSON));
    }

    protected String url(String path) {
        return "/api/schools/" + school.getId() + path;
    }
}
