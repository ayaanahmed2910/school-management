package com.school.management.fee.dto;

import com.school.management.fee.entity.PaymentOrderStatus;

import java.math.BigDecimal;

// keyId is the public Razorpay key. The secret key never leaves the backend.
public record PaymentOrderResponse(Long id, Long feeInvoiceId, BigDecimal amount, long amountInPaise,
                                   String currency, PaymentOrderStatus status,
                                   String razorpayOrderId, String razorpayPaymentId, String keyId) {
}
