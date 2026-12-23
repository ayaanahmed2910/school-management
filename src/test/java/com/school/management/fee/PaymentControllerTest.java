package com.school.management.fee;

import com.jayway.jsonpath.JsonPath;
import com.school.management.academic.entity.AcademicYear;
import com.school.management.academic.entity.SchoolClass;
import com.school.management.academic.entity.Term;
import com.school.management.academic.repository.AcademicYearRepository;
import com.school.management.academic.repository.SchoolClassRepository;
import com.school.management.academic.repository.TermRepository;
import com.school.management.enrollment.entity.Enrollment;
import com.school.management.enrollment.repository.EnrollmentRepository;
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
class PaymentControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired SchoolRepository schoolRepository;
    @Autowired SchoolClassRepository schoolClassRepository;
    @Autowired AcademicYearRepository academicYearRepository;
    @Autowired TermRepository termRepository;
    @Autowired UserAccountRepository userAccountRepository;
    @Autowired StudentRepository studentRepository;
    @Autowired EnrollmentRepository enrollmentRepository;
    @Autowired FeeInvoiceRepository feeInvoiceRepository;

    School school;
    Long classId;
    Long termId;
    Long enrollmentId;
    Long invoiceId;          // Tuition 5000
    Long accountantUserId;

    @BeforeEach
    void setUp() {
        school = schoolRepository.save(School.builder().code("PY01").name("Payment School").build());
        SchoolClass schoolClass = schoolClassRepository.save(SchoolClass.builder()
                .school(school).name("Class 5").displayOrder(5).build());
        AcademicYear year = academicYearRepository.save(AcademicYear.builder().school(school).name("2026-27")
                .startDate(LocalDate.of(2026, 4, 1)).endDate(LocalDate.of(2027, 3, 31)).build());
        Term term = termRepository.save(Term.builder().school(school).academicYear(year).name("Term 1")
                .startDate(LocalDate.of(2026, 4, 1)).endDate(LocalDate.of(2026, 9, 30)).build());
        classId = schoolClass.getId();
        termId = term.getId();

        accountantUserId = userAccountRepository.save(UserAccount.builder().school(school)
                .email("cash@test.com").passwordHash("x").fullName("Mr Cashier").role(Role.ACCOUNTANT).build()).getId();

        UserAccount studentUser = userAccountRepository.save(UserAccount.builder().school(school)
                .email("aisha@test.com").passwordHash("x").fullName("Aisha").role(Role.STUDENT).build());
        Student student = studentRepository.save(Student.builder().school(school).user(studentUser)
                .admissionNo("A001").dateOfBirth(LocalDate.of(2015, 1, 1)).gender(Gender.FEMALE)
                .guardianName("Parent").guardianPhone("9999999999").build());
        Enrollment enrollment = enrollmentRepository.save(Enrollment.builder().school(school).student(student)
                .schoolClass(schoolClass).academicYear(year).rollNo(1).build());
        enrollmentId = enrollment.getId();

        invoiceId = feeInvoiceRepository.save(FeeInvoice.builder().school(school).enrollment(enrollment).term(term)
                .feeType("Tuition").amount(new BigDecimal("5000")).dueDate(LocalDate.of(2026, 4, 15)).build()).getId();
    }

    RequestPostProcessor accountant() {
        return jwt().jwt(t -> t.subject(accountantUserId.toString()).claim("role", "ACCOUNTANT").claim("schoolId", school.getId()))
                .authorities(new SimpleGrantedAuthority("ROLE_ACCOUNTANT"));
    }

    ResultActions pay(String amount) throws Exception {
        return mockMvc.perform(post("/api/schools/{id}/payments", school.getId()).with(accountant())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"feeInvoiceId\":%d,\"amount\":%s,\"paidOn\":\"%s\",\"method\":\"UPI\",\"reference\":\"UPI123\"}"
                        .formatted(invoiceId, amount, LocalDate.now())));
    }

    ResultActions reverse(Long paymentId) throws Exception {
        return mockMvc.perform(post("/api/schools/{s}/payments/{p}/reverse", school.getId(), paymentId).with(accountant())
                .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Entered by mistake\"}"));
    }

    ResultActions studentBills() throws Exception {
        return mockMvc.perform(get("/api/schools/{id}/fee-invoices", school.getId()).with(accountant())
                .param("enrollmentId", enrollmentId.toString()));
    }

    @Test
    void partPayment_makesBillPartial() throws Exception {
        pay("2000").andExpect(status().isCreated())
                .andExpect(jsonPath("$.receivedBy").value("Mr Cashier"));

        studentBills().andExpect(status().isOk())
                .andExpect(jsonPath("$[0].paid").value(2000))
                .andExpect(jsonPath("$[0].balance").value(3000))
                .andExpect(jsonPath("$[0].status").value("PARTIAL"));
    }

    @Test
    void payingMoreThanBalance_returns400() throws Exception {
        pay("6000").andExpect(status().isBadRequest());
    }

    @Test
    void fullPayment_removesBillFromDues() throws Exception {
        String duesUrl = "/api/schools/{id}/fee-invoices/dues";
        mockMvc.perform(get(duesUrl, school.getId()).with(accountant())
                        .param("termId", termId.toString()).param("classId", classId.toString()))
                .andExpect(jsonPath("$.length()").value(1));

        pay("5000").andExpect(status().isCreated());

        mockMvc.perform(get(duesUrl, school.getId()).with(accountant())
                        .param("termId", termId.toString()).param("classId", classId.toString()))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void reversal_restoresBalance_andOnlyOnce() throws Exception {
        String body = pay("2000").andReturn().getResponse().getContentAsString();
        Long paymentId = ((Number) JsonPath.read(body, "$.id")).longValue();   // read "id" from the JSON

        reverse(paymentId).andExpect(status().isCreated())
                .andExpect(jsonPath("$.amount").value(-2000))
                .andExpect(jsonPath("$.reversalOfId").value(paymentId));

        studentBills().andExpect(jsonPath("$[0].balance").value(5000))
                .andExpect(jsonPath("$[0].status").value("UNPAID"));

        reverse(paymentId).andExpect(status().isConflict());     // second time: 409
    }
}
