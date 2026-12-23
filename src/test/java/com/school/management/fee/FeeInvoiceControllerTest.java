package com.school.management.fee;

import com.school.management.academic.entity.AcademicYear;
import com.school.management.academic.entity.SchoolClass;
import com.school.management.academic.entity.Term;
import com.school.management.academic.repository.AcademicYearRepository;
import com.school.management.academic.repository.SchoolClassRepository;
import com.school.management.academic.repository.TermRepository;
import com.school.management.enrollment.entity.Enrollment;
import com.school.management.enrollment.repository.EnrollmentRepository;
import com.school.management.fee.entity.FeeStructure;
import com.school.management.fee.repository.FeeStructureRepository;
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

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class FeeInvoiceControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired SchoolRepository schoolRepository;
    @Autowired SchoolClassRepository schoolClassRepository;
    @Autowired AcademicYearRepository academicYearRepository;
    @Autowired TermRepository termRepository;
    @Autowired FeeStructureRepository feeStructureRepository;
    @Autowired UserAccountRepository userAccountRepository;
    @Autowired StudentRepository studentRepository;
    @Autowired EnrollmentRepository enrollmentRepository;

    School school;
    SchoolClass schoolClass;
    Term term;
    FeeStructure tuition;
    Long firstEnrollmentId;

    @BeforeEach
    void setUp() {
        school = schoolRepository.save(School.builder().code("FI01").name("Invoice School").build());
        schoolClass = schoolClassRepository.save(SchoolClass.builder()
                .school(school).name("Class 5").displayOrder(5).build());
        AcademicYear year = academicYearRepository.save(AcademicYear.builder().school(school).name("2026-27")
                .startDate(LocalDate.of(2026, 4, 1)).endDate(LocalDate.of(2027, 3, 31)).build());
        term = termRepository.save(Term.builder().school(school).academicYear(year).name("Term 1")
                .startDate(LocalDate.of(2026, 4, 1)).endDate(LocalDate.of(2026, 9, 30)).build());

        // price list: Tuition 5000 + Transport 1500 per term
        tuition = feeStructureRepository.save(FeeStructure.builder().school(school).schoolClass(schoolClass)
                .academicYear(year).feeType("Tuition").amountPerTerm(new BigDecimal("5000")).build());
        feeStructureRepository.save(FeeStructure.builder().school(school).schoolClass(schoolClass)
                .academicYear(year).feeType("Transport").amountPerTerm(new BigDecimal("1500")).build());

        // 2 students in Class 5
        firstEnrollmentId = enroll(year, "Aisha", "A001", 1);
        enroll(year, "Bilal", "A002", 2);
    }

    Long enroll(AcademicYear year, String name, String admissionNo, int rollNo) {
        UserAccount user = userAccountRepository.save(UserAccount.builder().school(school)
                .email(admissionNo.toLowerCase() + "@test.com").passwordHash("x")
                .fullName(name).role(Role.STUDENT).build());
        Student student = studentRepository.save(Student.builder().school(school).user(user)
                .admissionNo(admissionNo).dateOfBirth(LocalDate.of(2015, 1, 1)).gender(Gender.FEMALE)
                .guardianName("Parent").guardianPhone("9999999999").build());
        return enrollmentRepository.save(Enrollment.builder().school(school).student(student)
                .schoolClass(schoolClass).academicYear(year).rollNo(rollNo).build()).getId();
    }

    RequestPostProcessor accountant() {
        return jwt().jwt(t -> t.claim("role", "ACCOUNTANT").claim("schoolId", school.getId()))
                .authorities(new SimpleGrantedAuthority("ROLE_ACCOUNTANT"));
    }

    ResultActions generate(String dueDate) throws Exception {
        return mockMvc.perform(post("/api/schools/{id}/fee-invoices/generate", school.getId()).with(accountant())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"termId\":%d,\"schoolClassId\":%d,\"dueDate\":\"%s\"}"
                        .formatted(term.getId(), schoolClass.getId(), dueDate)));
    }

    @Test
    void generateMakesOneBillPerStudentPerFee() throws Exception {
        generate("2026-04-15")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.created").value(4))      // 2 students x 2 fees
                .andExpect(jsonPath("$.skipped").value(0));
    }

    @Test
    void generatingTwice_skipsExistingBills() throws Exception {
        generate("2026-04-15");
        generate("2026-04-15")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.created").value(0))
                .andExpect(jsonPath("$.skipped").value(4));
    }

    @Test
    void priceChangeDoesNotChangeOldBills() throws Exception {
        generate("2026-04-15");
        tuition.setAmountPerTerm(new BigDecimal("9999"));     // price goes up AFTER billing

        mockMvc.perform(get("/api/schools/{id}/fee-invoices", school.getId()).with(accountant())
                        .param("enrollmentId", firstEnrollmentId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].feeType").value("Transport"))
                .andExpect(jsonPath("$[1].feeType").value("Tuition"))
                .andExpect(jsonPath("$[1].amount").value(5000));        // still the old price
    }

    @Test
    void dueDateBeforeTermStarts_returns400() throws Exception {
        generate("2026-03-01").andExpect(status().isBadRequest());
    }
}
