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
import com.school.management.fee.entity.Payment;
import com.school.management.fee.entity.PaymentMethod;
import com.school.management.fee.repository.FeeInvoiceRepository;
import com.school.management.fee.repository.PaymentRepository;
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
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.HexFormat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// A small pretend Razorpay runs inside this test, so no real account and no internet is needed
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class StudentPaymentControllerTest {

    static final String SECRET = "test-secret";
    static HttpServer razorpay;

    static int ordersCreated;
    static String lastOrderBody;
    static String payments;          // the "items" that Razorpay answers with
    static int captures;
    static boolean down;

    @DynamicPropertySource
    static void startPretendRazorpay(DynamicPropertyRegistry registry) throws IOException {
        razorpay = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        razorpay.createContext("/v1/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            String answer;
            if (path.equals("/v1/orders")) {
                ordersCreated++;
                lastOrderBody = body;
                answer = "{\"id\":\"order_%d\",\"status\":\"created\"}".formatted(ordersCreated);
            } else if (path.endsWith("/capture")) {
                captures++;
                answer = payment("pay_1", "captured", 500000, "order_1");
            } else {
                answer = "{\"count\":1,\"items\":[" + payments + "]}";
            }
            byte[] bytes = answer.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(down ? 500 : 200, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        razorpay.start();
        registry.add("app.razorpay.base-url", () -> "http://localhost:" + razorpay.getAddress().getPort());
        registry.add("app.razorpay.key-id", () -> "rzp_test_key");
        registry.add("app.razorpay.key-secret", () -> SECRET);
    }

    @AfterAll
    static void stopPretendRazorpay() {
        razorpay.stop(0);
    }

    static String payment(String id, String status, long paise, String orderId) {
        return "{\"id\":\"%s\",\"status\":\"%s\",\"amount\":%d,\"currency\":\"INR\",\"order_id\":\"%s\",\"method\":\"upi\"}"
                .formatted(id, status, paise, orderId);
    }

    @Autowired MockMvc mockMvc;
    @Autowired SchoolRepository schoolRepository;
    @Autowired SchoolClassRepository schoolClassRepository;
    @Autowired AcademicYearRepository academicYearRepository;
    @Autowired TermRepository termRepository;
    @Autowired UserAccountRepository userAccountRepository;
    @Autowired ParentStudentRepository parentStudentRepository;
    @Autowired StudentRepository studentRepository;
    @Autowired EnrollmentRepository enrollmentRepository;
    @Autowired FeeInvoiceRepository feeInvoiceRepository;
    @Autowired PaymentRepository paymentRepository;

    School school;
    SchoolClass schoolClass;
    AcademicYear year;
    Term term;
    UserAccount aisha;
    UserAccount bilal;
    FeeInvoice bill;          // Aisha, Tuition 5000

    @BeforeEach
    void setUp() {
        ordersCreated = 0;
        captures = 0;
        payments = "";
        down = false;

        school = schoolRepository.save(School.builder().code("OP01").name("Online School").build());
        schoolClass = schoolClassRepository.save(SchoolClass.builder()
                .school(school).name("Class 5").displayOrder(5).build());
        year = academicYearRepository.save(AcademicYear.builder().school(school).name("2026-27")
                .startDate(LocalDate.of(2026, 4, 1)).endDate(LocalDate.of(2027, 3, 31)).build());
        term = termRepository.save(Term.builder().school(school).academicYear(year).name("Term 1")
                .startDate(LocalDate.of(2026, 4, 1)).endDate(LocalDate.of(2026, 9, 30)).build());

        aisha = newUser("Aisha");
        bilal = newUser("Bilal");
        Student student = studentRepository.save(Student.builder().school(school).user(aisha)
                .admissionNo("A001").dateOfBirth(LocalDate.of(2015, 1, 1)).gender(Gender.FEMALE)
                .guardianName("Parent").guardianPhone("9999999999").build());
        Enrollment enrollment = enrollmentRepository.save(Enrollment.builder().school(school).student(student)
                .schoolClass(schoolClass).academicYear(year).rollNo(1).build());
        bill = feeInvoiceRepository.save(FeeInvoice.builder().school(school).enrollment(enrollment).term(term)
                .feeType("Tuition").amount(new BigDecimal("5000")).dueDate(LocalDate.of(2026, 4, 15)).build());
    }

    UserAccount newUser(String name) {
        return userAccountRepository.save(UserAccount.builder().school(school)
                .email(name.toLowerCase() + "@online.com").passwordHash("x").fullName(name).role(Role.STUDENT).build());
    }

    ResultActions call(UserAccount user, String role, String path, String body) throws Exception {
        return mockMvc.perform(post("/api/schools/{id}/students/me/payment-orders" + path, school.getId())
                .with(jwt().jwt(t -> t.subject(user.getId().toString()).claim("role", role).claim("schoolId", school.getId()))
                        .authorities(new SimpleGrantedAuthority("ROLE_" + role)))
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    ResultActions start(UserAccount user) throws Exception {
        return call(user, "STUDENT", "", "{\"feeInvoiceId\":%d}".formatted(bill.getId()));
    }

    long startedOrderId() throws Exception {
        String body = start(aisha).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    ResultActions verify(long orderId, String paymentId, String signature) throws Exception {
        return call(aisha, "STUDENT", "/" + orderId + "/verify",
                "{\"razorpayPaymentId\":\"%s\",\"razorpaySignature\":\"%s\"}".formatted(paymentId, signature));
    }

    ResultActions refresh(UserAccount user, long orderId) throws Exception {
        return call(user, "STUDENT", "/" + orderId + "/refresh", "");
    }

    static String sign(String text) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(text.getBytes(StandardCharsets.UTF_8)));
    }

    void assertPaid(String expected) {
        assertThat(paymentRepository.paidSoFar(bill.getId())).isEqualByComparingTo(expected);
    }

    void payCashAtOffice(String amount) {
        paymentRepository.save(Payment.builder().school(school).feeInvoice(bill).amount(new BigDecimal(amount))
                .paidOn(LocalDate.now()).method(PaymentMethod.CASH).receivedBy(bilal).build());
    }

    @Test
    void start_usesTheBalanceFromTheDatabase_inPaise() throws Exception {
        payCashAtOffice("1500.50");

        start(aisha).andExpect(status().isCreated())
                .andExpect(jsonPath("$.razorpayOrderId").value("order_1"))
                .andExpect(jsonPath("$.amount").value(3499.50))
                .andExpect(jsonPath("$.amountInPaise").value(349950))
                .andExpect(jsonPath("$.keyId").value("rzp_test_key"))
                .andExpect(jsonPath("$.status").value("CREATED"));
        assertThat((Integer) JsonPath.read(lastOrderBody, "$.amount")).isEqualTo(349950);
        assertPaid("1500.50");                      // starting does not reduce the bill
    }

    @Test
    void verifiedPayment_paysTheBill_onlyOnce() throws Exception {
        long orderId = startedOrderId();
        payments = payment("pay_0", "failed", 500000, "order_1") + "," + payment("pay_1", "captured", 500000, "order_1");

        for (int i = 0; i < 2; i++) {
            verify(orderId, "pay_1", sign("order_1|pay_1")).andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("PAID"))
                    .andExpect(jsonPath("$.razorpayPaymentId").value("pay_1"));
        }
        assertPaid("5000");
        start(aisha).andExpect(status().isBadRequest());        // nothing left to pay
    }

    @Test
    void wrongSignature_returns400_andSavesNothing() throws Exception {
        long orderId = startedOrderId();
        payments = payment("pay_1", "captured", 500000, "order_1");

        verify(orderId, "pay_1", sign("order_2|pay_1")).andExpect(status().isBadRequest());
        assertPaid("0");
    }

    @Test
    void goodSignature_butRazorpaySaysFailed_savesNothing() throws Exception {
        long orderId = startedOrderId();
        payments = payment("pay_1", "failed", 500000, "order_1");

        verify(orderId, "pay_1", sign("order_1|pay_1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CREATED"));
        assertPaid("0");
    }

    @Test
    void wrongAmount_savesNothing() throws Exception {
        long orderId = startedOrderId();
        payments = payment("pay_1", "captured", 100, "order_1");

        refresh(aisha, orderId).andExpect(jsonPath("$.status").value("CREATED"));
        assertPaid("0");
    }

    @Test
    void reservedMoney_isCaptured() throws Exception {
        long orderId = startedOrderId();
        payments = payment("pay_1", "authorized", 500000, "order_1");

        refresh(aisha, orderId).andExpect(jsonPath("$.status").value("PAID"));
        assertThat(captures).isEqualTo(1);
        assertPaid("5000");
    }

    @Test
    void internetStopped_nextClickFindsTheOldPayment() throws Exception {
        startedOrderId();
        payments = payment("pay_1", "captured", 500000, "order_1");

        start(aisha).andExpect(jsonPath("$.status").value("PAID"));
        assertThat(ordersCreated).isEqualTo(1);
        assertPaid("5000");
    }

    @Test
    void secondClick_usesTheSameOrder() throws Exception {
        long first = startedOrderId();
        assertThat(startedOrderId()).isEqualTo(first);
        assertThat(ordersCreated).isEqualTo(1);
    }

    @Test
    void billPaidInCashMeanwhile_needsRefund() throws Exception {
        long orderId = startedOrderId();
        payCashAtOffice("5000");
        payments = payment("pay_1", "captured", 500000, "order_1");

        refresh(aisha, orderId).andExpect(jsonPath("$.status").value("REFUND_NEEDED"));
        assertPaid("5000");
    }

    @Test
    void anotherStudent_cannotUseTheBillOrTheOrder() throws Exception {
        long orderId = startedOrderId();
        start(bilal).andExpect(status().isNotFound());
        refresh(bilal, orderId).andExpect(status().isNotFound());
    }

    @Test
    void parentPaysTheBillOfTheirChild_butNotOfOthers() throws Exception {
        UserAccount sara = userAccountRepository.save(UserAccount.builder().school(school)
                .email("sara@online.com").passwordHash("x").fullName("Sara").role(Role.PARENT).build());
        String body = "{\"feeInvoiceId\":%d}".formatted(bill.getId());
        callAsParent(sara, "", body).andExpect(status().isNotFound());                // not linked

        parentStudentRepository.save(ParentStudent.builder().school(school).parent(sara)
                .student(bill.getEnrollment().getStudent()).relation(Relation.MOTHER).build());
        String answer = callAsParent(sara, "", body).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        payments = payment("pay_1", "captured", 500000, "order_1");
        callAsParent(sara, "/" + JsonPath.read(answer, "$.id") + "/verify",
                "{\"razorpayPaymentId\":\"pay_1\",\"razorpaySignature\":\"%s\"}".formatted(sign("order_1|pay_1")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PAID"));
        assertPaid("5000");
    }

    ResultActions callAsParent(UserAccount parent, String path, String body) throws Exception {
        return mockMvc.perform(post("/api/schools/{id}/parents/me/payment-orders" + path, school.getId())
                .with(jwt().jwt(t -> t.subject(parent.getId().toString()).claim("role", "PARENT").claim("schoolId", school.getId()))
                        .authorities(new SimpleGrantedAuthority("ROLE_PARENT")))
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void teacher_returns403() throws Exception {
        call(aisha, "TEACHER", "", "{\"feeInvoiceId\":%d}".formatted(bill.getId())).andExpect(status().isForbidden());
    }

    @Test
    void razorpayDown_returns502() throws Exception {
        down = true;
        start(aisha).andExpect(status().isBadGateway());
    }

    @Test
    void cashier_cannotTypeARazorpayPayment() throws Exception {
        mockMvc.perform(post("/api/schools/{id}/payments", school.getId())
                        .with(jwt().jwt(t -> t.subject(bilal.getId().toString()).claim("role", "ACCOUNTANT").claim("schoolId", school.getId()))
                                .authorities(new SimpleGrantedAuthority("ROLE_ACCOUNTANT")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"feeInvoiceId\":%d,\"amount\":5000,\"paidOn\":\"%s\",\"method\":\"RAZORPAY\"}"
                                .formatted(bill.getId(), LocalDate.now())))
                .andExpect(status().isBadRequest());
    }
}
