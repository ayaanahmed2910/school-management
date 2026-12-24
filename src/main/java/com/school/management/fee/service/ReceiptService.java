package com.school.management.fee.service;

import com.school.management.common.exception.BusinessRuleException;
import com.school.management.common.exception.ResourceNotFoundException;
import com.school.management.common.pdf.PdfPage;
import com.school.management.email.entity.EmailKind;
import com.school.management.email.service.ParentEmails;
import com.school.management.enrollment.entity.Enrollment;
import com.school.management.fee.entity.FeeInvoice;
import com.school.management.fee.entity.Payment;
import com.school.management.fee.entity.PaymentMethod;
import com.school.management.fee.repository.PaymentRepository;
import com.school.management.student.entity.Student;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;

import java.math.BigDecimal;

// Makes the receipt of one payment as a PDF, and sends it to the parents
@Service
@RequiredArgsConstructor
public class ReceiptService {

    // "this payment is saved": told by PaymentServiceImpl and OnlinePaymentServiceImpl
    public record PaymentSaved(Long schoolId, Long paymentId) {
    }

    private final PaymentRepository paymentRepository;
    private final ParentEmails parentEmails;

    @Transactional(readOnly = true)
    public byte[] pdf(Long schoolId, Long paymentId) {
        return draw(find(schoolId, paymentId));
    }

    // Runs only AFTER the payment is safe in the database. A problem with the email can never undo a payment.
    @TransactionalEventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onPaymentSaved(PaymentSaved saved) {
        sendReceipt(saved.schoolId(), saved.paymentId());
    }

    @Transactional
    public void sendReceipt(Long schoolId, Long paymentId) {
        Payment payment = find(schoolId, paymentId);
        Student student = payment.getFeeInvoice().getEnrollment().getStudent();
        if (!parentEmails.isReady() || !parentEmails.hasParents(student)) {
            return;
        }
        String name = student.getUser().getFullName();
        String amount = PdfPage.money(payment.getAmount());
        parentEmails.send(student, EmailKind.RECEIPT, "receipt:" + payment.getId(),
                "Fee receipt for " + name + ", " + amount,
                new String[]{"We received " + amount + " for " + name + ": " + billName(payment.getFeeInvoice()) + ".",
                             "The receipt is in the attached PDF."},
                "receipt-" + payment.getId() + ".pdf", draw(payment));
    }

    private Payment find(Long schoolId, Long paymentId) {
        Payment payment = paymentRepository.findByIdAndSchoolId(paymentId, schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment", paymentId));
        if (payment.getReversalOf() != null) {
            throw new BusinessRuleException("A cancelled payment has no receipt");
        }
        return payment;
    }

    private byte[] draw(Payment payment) {
        FeeInvoice bill = payment.getFeeInvoice();
        Enrollment enrollment = bill.getEnrollment();
        Student student = enrollment.getStudent();
        boolean online = payment.getMethod() == PaymentMethod.RAZORPAY;

        PdfPage page = new PdfPage(payment.getSchool().getName(), "Fee receipt, " + enrollment.getAcademicYear().getName());
        if (paymentRepository.existsByReversalOfId(payment.getId())) {
            page.bold("CANCELLED. This receipt is not valid.");
        }
        page.facts("Payment no.", payment.getId().toString(), "Date", PdfPage.date(payment.getPaidOn()),
                "Student", student.getUser().getFullName(),
                "Class", enrollment.getSchoolClass().getName() + ", roll no. " + enrollment.getRollNo(),
                "Admission number", student.getAdmissionNo(), "Fee", billName(bill),
                "Paid by", methodName(payment.getMethod()),
                "Reference", payment.getReference() == null || payment.getReference().isBlank() ? "-" : payment.getReference(),
                online ? "Paid online by" : "Received by", payment.getReceivedBy().getFullName());
        page.text("Amount received");
        page.bold(PdfPage.money(payment.getAmount()));

        BigDecimal left = bill.getAmount().subtract(paymentRepository.paidSoFar(bill.getId()));
        page.text("The bill is " + PdfPage.money(bill.getAmount()) + ". " + (left.signum() > 0
                ? PdfPage.money(left) + " is still to pay on the day this receipt was made." : "It is fully paid."));
        return page.finish();
    }

    private String billName(FeeInvoice bill) {
        return bill.getFeeType() + ", " + bill.getTerm().getName();
    }

    private String methodName(PaymentMethod method) {
        return switch (method) {
            case CASH -> "Cash";
            case UPI -> "UPI";
            case CARD -> "Card";
            case BANK_TRANSFER -> "Bank transfer";
            case CHEQUE -> "Cheque";
            case RAZORPAY -> "Razorpay (online)";
        };
    }
}
