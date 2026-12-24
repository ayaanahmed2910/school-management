package com.school.management.fee.service.impl;

import com.school.management.common.exception.BusinessRuleException;
import com.school.management.common.exception.ResourceNotFoundException;
import com.school.management.fee.dto.PaymentOrderResponse;
import com.school.management.fee.dto.VerifyPaymentRequest;
import com.school.management.fee.entity.FeeInvoice;
import com.school.management.fee.entity.Payment;
import com.school.management.fee.entity.PaymentMethod;
import com.school.management.fee.entity.PaymentOrder;
import com.school.management.fee.entity.PaymentOrderStatus;
import com.school.management.fee.mapper.PaymentOrderMapper;
import com.school.management.fee.razorpay.RazorpayClient;
import com.school.management.fee.razorpay.RazorpayPayment;
import com.school.management.fee.repository.FeeInvoiceRepository;
import com.school.management.fee.repository.PaymentOrderRepository;
import com.school.management.fee.repository.PaymentRepository;
import com.school.management.fee.service.OnlinePaymentService;
import com.school.management.fee.service.ReceiptService.PaymentSaved;
import com.school.management.user.repository.UserAccountRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class OnlinePaymentServiceImpl implements OnlinePaymentService {

    private final PaymentOrderRepository paymentOrderRepository;
    private final PaymentRepository paymentRepository;
    private final FeeInvoiceRepository feeInvoiceRepository;
    private final UserAccountRepository userAccountRepository;
    private final RazorpayClient razorpayClient;
    private final ApplicationEventPublisher events;

    // Step 1: the student or the parent clicked "Pay now"
    @Override
    public PaymentOrderResponse start(Long schoolId, Long userId, Long feeInvoiceId) {
        FeeInvoice invoice = feeInvoiceRepository
                .findBillToPay(feeInvoiceId, schoolId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice", feeInvoiceId));

        // An earlier try may be paid already, e.g. the internet stopped before we heard about it
        List<PaymentOrder> open = paymentOrderRepository
                .findWithLockByFeeInvoiceIdAndStatusOrderByIdAsc(feeInvoiceId, PaymentOrderStatus.CREATED);
        for (PaymentOrder order : open) {
            checkWithRazorpay(order);
            if (order.getStatus() != PaymentOrderStatus.CREATED) {
                return toResponse(order);
            }
        }

        BigDecimal balance = balanceOf(invoice);
        if (balance.signum() <= 0) {
            throw new BusinessRuleException("This bill is already paid");
        }
        // Same person, same amount: use the old order again, so one bill can't be paid twice by mistake
        for (PaymentOrder order : open) {
            if (order.getAmount().compareTo(balance) == 0 && order.getStartedBy().getId().equals(userId)) {
                return toResponse(order);
            }
        }

        String razorpayOrderId = razorpayClient.createOrder(
                balance.movePointRight(2).longValueExact(), "bill-" + feeInvoiceId);
        return toResponse(paymentOrderRepository.save(PaymentOrder.builder()
                .school(invoice.getSchool()).feeInvoice(invoice)
                .startedBy(userAccountRepository.getReferenceById(userId))
                .amount(balance).razorpayOrderId(razorpayOrderId).build()));
    }

    // Step 2: the Razorpay window says "paid". We do not believe it before we checked.
    @Override
    public PaymentOrderResponse verify(Long schoolId, Long userId, Long orderId, VerifyPaymentRequest request) {
        PaymentOrder order = findOrder(schoolId, userId, orderId);
        // the order id comes from OUR database, not from the browser
        if (!razorpayClient.isSignatureValid(order.getRazorpayOrderId(),
                request.razorpayPaymentId(), request.razorpaySignature())) {
            throw new BusinessRuleException("The payment could not be verified");
        }
        checkWithRazorpay(order);
        return toResponse(order);
    }

    // The window was closed or the internet stopped: ask Razorpay what happened
    @Override
    public PaymentOrderResponse refresh(Long schoolId, Long userId, Long orderId) {
        PaymentOrder order = findOrder(schoolId, userId, orderId);
        checkWithRazorpay(order);
        return toResponse(order);
    }

    private PaymentOrder findOrder(Long schoolId, Long userId, Long orderId) {
        return paymentOrderRepository.findWithLockByIdAndSchoolIdAndStartedById(orderId, schoolId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment order", orderId));
    }

    // Asks Razorpay if the money arrived. If yes, saves the payment. Safe to call many times.
    private void checkWithRazorpay(PaymentOrder order) {
        if (order.getStatus() != PaymentOrderStatus.CREATED) {
            return;                                          // already finished
        }
        for (RazorpayPayment found : razorpayClient.paymentsOf(order.getRazorpayOrderId())) {
            boolean rightMoney = found.amount() == order.amountInPaise()
                    && RazorpayClient.CURRENCY.equals(found.currency())
                    && order.getRazorpayOrderId().equals(found.orderId());
            if (!rightMoney) {
                continue;
            }
            RazorpayPayment payment = "authorized".equals(found.status()) ? razorpayClient.capture(found) : found;
            if ("captured".equals(payment.status())) {
                save(order, payment.id());
                return;
            }
        }
    }

    private void save(PaymentOrder order, String razorpayPaymentId) {
        // LOCK the bill, the same way as PaymentServiceImpl does for the cashier
        FeeInvoice invoice = feeInvoiceRepository
                .findWithLockByIdAndSchoolId(order.getFeeInvoice().getId(), order.getSchool().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Invoice", order.getFeeInvoice().getId()));

        // e.g. the parent paid cash at the office while the Razorpay window was open
        if (order.getAmount().compareTo(balanceOf(invoice)) > 0) {
            order.markRefundNeeded(razorpayPaymentId);
            log.warn("Refund needed: Razorpay payment {} is more than the balance of bill {}",
                    razorpayPaymentId, invoice.getId());
            return;
        }
        Payment payment = paymentRepository.save(Payment.builder()
                .school(order.getSchool()).feeInvoice(invoice)
                .amount(order.getAmount()).paidOn(LocalDate.now())
                .method(PaymentMethod.RAZORPAY).reference(razorpayPaymentId)
                .receivedBy(order.getStartedBy())            // nobody at the office took this money
                .build());
        order.markPaid(razorpayPaymentId, payment);
        events.publishEvent(new PaymentSaved(order.getSchool().getId(), payment.getId()));   // the receipt goes to the parents
    }

    private BigDecimal balanceOf(FeeInvoice invoice) {
        return invoice.getAmount().subtract(paymentRepository.paidSoFar(invoice.getId()));
    }

    private PaymentOrderResponse toResponse(PaymentOrder order) {
        return PaymentOrderMapper.toResponse(order, razorpayClient.getKeyId());
    }
}
