package com.school.management.fee.service;

import com.school.management.fee.repository.FeeInvoiceRepository;
import com.school.management.fee.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

// A student sees only their own bills and payments, and a parent only those of their children.
// Other roles are not limited here.
@Component("feeAccess")   // the name we use inside @PreAuthorize
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FeeAccess {

    private static final Set<String> FAMILY = Set.of("STUDENT", "PARENT");

    private final FeeInvoiceRepository feeInvoiceRepository;
    private final PaymentRepository paymentRepository;

    public boolean toBill(Long schoolId, Long billId) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (!(auth instanceof JwtAuthenticationToken jwt) || !FAMILY.contains(jwt.getToken().getClaimAsString("role"))) {
            return true;
        }
        return feeInvoiceRepository.findBillToPay(billId, schoolId, Long.valueOf(jwt.getToken().getSubject())).isPresent();
    }

    public boolean toPayment(Long schoolId, Long paymentId) {
        return paymentRepository.findByIdAndSchoolId(paymentId, schoolId)
                .map(payment -> toBill(schoolId, payment.getFeeInvoice().getId()))
                .orElse(true);                       // does not exist: let the service answer 404
    }
}
