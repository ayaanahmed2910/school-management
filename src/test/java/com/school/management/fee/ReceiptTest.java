package com.school.management.fee;

import com.school.management.SchoolTest;
import com.school.management.academic.entity.Term;
import com.school.management.common.pdf.PdfPage;
import com.school.management.email.repository.EmailMessageRepository;
import com.school.management.fee.entity.*;
import com.school.management.fee.service.ReceiptService;
import com.school.management.user.entity.UserAccount;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openpdf.text.pdf.PdfReader;
import org.openpdf.text.pdf.parser.PdfTextExtractor;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ReceiptTest extends SchoolTest {

    @Autowired ReceiptService receiptService;
    @Autowired EmailMessageRepository emailMessageRepository;

    FeeInvoice bill;
    Payment payment;

    @BeforeEach
    void setUp() {
        Term term = Term.builder().school(school).academicYear(year).name("Term 1")
                .startDate(year.getStartDate()).endDate(year.getEndDate()).build();
        entityManager.persist(term);
        bill = FeeInvoice.builder().school(school).enrollment(aisha).term(term).feeType("Tuition")
                .amount(new BigDecimal("125000")).dueDate(LocalDate.now()).build();
        entityManager.persist(bill);
        payment = Payment.builder().school(school).feeInvoice(bill).amount(new BigDecimal("100000"))
                .paidOn(LocalDate.now()).method(PaymentMethod.CASH).receivedBy(admin).build();
        entityManager.persist(payment);
        entityManager.flush();
    }

    String text(byte[] pdf) throws Exception {
        return new PdfTextExtractor(new PdfReader(pdf)).getTextFromPage(1);
    }

    @Test
    void theFamilyGetsTheReceipt_butNobodyElse() throws Exception {
        String receipt = url("/payments/" + payment.getId() + "/receipt");
        String payments = url("/payments?feeInvoiceId=" + bill.getId());
        for (UserAccount who : new UserAccount[]{admin, parent, aisha.getStudent().getUser()}) {
            byte[] pdf = call(get(receipt), who).andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
            assertThat(text(pdf)).contains("Test School", "aisha", "Rs. 1,00,000.00", "Rs. 25,000.00 is still to pay");
            call(get(payments), who).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        }
        for (UserAccount who : new UserAccount[]{teacher, bilal.getStudent().getUser()}) {
            call(get(receipt), who).andExpect(status().isForbidden());
            call(get(payments), who).andExpect(status().isForbidden());
        }
    }

    @Test
    void theParentGetsTheReceiptByEmail_onlyOnce() {
        receiptService.sendReceipt(school.getId(), payment.getId());
        receiptService.sendReceipt(school.getId(), payment.getId());
        assertThat(emailMessageRepository.findAll()).filteredOn(e -> e.getSchool().getId().equals(school.getId()))
                .singleElement().satisfies(e -> {
                    assertThat(e.getSubject()).isEqualTo("Fee receipt for aisha, Rs. 1,00,000.00");
                    assertThat(text(e.getAttachment())).contains("Tuition, Term 1");
                });
    }

    @Test
    void cancelledPayment_saysItOnTheReceipt() throws Exception {
        call(post(url("/payments/" + payment.getId() + "/reverse")).content("{\"reason\":\"Wrong student\"}"), admin)
                .andExpect(status().isCreated());
        byte[] pdf = call(get(url("/payments/" + payment.getId() + "/receipt")), admin)
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(text(pdf)).contains("CANCELLED");
    }

    @Test
    void moneyIsWrittenTheIndianWay() {
        assertThat(PdfPage.money(new BigDecimal("999"))).isEqualTo("Rs. 999.00");
        assertThat(PdfPage.money(new BigDecimal("1250.5"))).isEqualTo("Rs. 1,250.50");
        assertThat(PdfPage.money(new BigDecimal("12345678"))).isEqualTo("Rs. 1,23,45,678.00");
    }
}
