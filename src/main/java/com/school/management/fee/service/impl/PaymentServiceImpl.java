package com.school.management.fee.service.impl;

import com.school.management.common.exception.BusinessRuleException;
import com.school.management.common.exception.DuplicateResourceException;
import com.school.management.common.exception.ResourceNotFoundException;
import com.school.management.fee.dto.PaymentRequest;
import com.school.management.fee.dto.PaymentResponse;
import com.school.management.fee.dto.ReversalRequest;
import com.school.management.fee.entity.FeeInvoice;
import com.school.management.fee.entity.Payment;
import com.school.management.fee.entity.PaymentMethod;
import com.school.management.fee.mapper.PaymentMapper;
import com.school.management.fee.repository.FeeInvoiceRepository;
import com.school.management.fee.repository.PaymentRepository;
import com.school.management.fee.service.PaymentService;
import com.school.management.fee.service.ReceiptService.PaymentSaved;
import com.school.management.user.repository.UserAccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepository;
    private final FeeInvoiceRepository feeInvoiceRepository;
    private final UserAccountRepository userAccountRepository;
    private final ApplicationEventPublisher events;

    @Override
    @Transactional
    public PaymentResponse record(Long schoolId, Long userId, PaymentRequest request) {
        // online payments are saved only after Razorpay confirms them
        if (request.method() == PaymentMethod.RAZORPAY) {
            throw new BusinessRuleException("Razorpay payments are saved automatically");
        }
        // LOCK the bill: a second cashier waits here until we are done
        FeeInvoice invoice = feeInvoiceRepository.findWithLockByIdAndSchoolId(request.feeInvoiceId(), schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice", request.feeInvoiceId()));

        // Rule 1: no future dates
        if (request.paidOn().isAfter(LocalDate.now())) {
            throw new BusinessRuleException("Payment date cannot be in the future");
        }
        // Rule 2: no overpaying
        BigDecimal balance = invoice.getAmount().subtract(paymentRepository.paidSoFar(invoice.getId()));
        if (request.amount().compareTo(balance) > 0) {
            throw new BusinessRuleException("Amount is more than the balance due (" + balance + ")");
        }

        Payment saved = paymentRepository.save(Payment.builder()
                .school(invoice.getSchool()).feeInvoice(invoice)
                .amount(request.amount()).paidOn(request.paidOn())
                .method(request.method()).reference(request.reference())
                .receivedBy(userAccountRepository.getReferenceById(userId))
                .build());
        events.publishEvent(new PaymentSaved(schoolId, saved.getId()));      // the receipt goes to the parents

        return PaymentMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public PaymentResponse reverse(Long schoolId, Long userId, Long paymentId, ReversalRequest request) {
        Payment original = paymentRepository.findByIdAndSchoolId(paymentId, schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment", paymentId));

        // Rule 1: a reversal itself can't be reversed
        if (original.getReversalOf() != null) {
            throw new BusinessRuleException("A reversal cannot be reversed");
        }
        // lock the bill, so two reversals at the same moment can't both pass
        feeInvoiceRepository.findWithLockByIdAndSchoolId(original.getFeeInvoice().getId(), schoolId);

        // Rule 2: only once
        if (paymentRepository.existsByReversalOfId(original.getId())) {
            throw new DuplicateResourceException("Payment " + paymentId + " is already reversed");
        }

        Payment reversal = paymentRepository.save(Payment.builder()
                .school(original.getSchool()).feeInvoice(original.getFeeInvoice())
                .amount(original.getAmount().negate())          // 2000 -> -2000
                .paidOn(LocalDate.now())
                .method(original.getMethod()).reference(original.getReference())
                .reversalOf(original).note(request.reason())
                .receivedBy(userAccountRepository.getReferenceById(userId))
                .build());
        return PaymentMapper.toResponse(reversal);
    }

    @Override
    public List<PaymentResponse> history(Long schoolId, Long feeInvoiceId) {
        return paymentRepository.findBySchoolIdAndFeeInvoiceIdOrderByIdAsc(schoolId, feeInvoiceId)
                .stream().map(PaymentMapper::toResponse).toList();
    }
}
