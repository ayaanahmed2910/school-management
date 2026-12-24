package com.school.management.fee.service;

import com.school.management.fee.dto.PaymentOrderResponse;
import com.school.management.fee.dto.VerifyPaymentRequest;

public interface OnlinePaymentService {

    PaymentOrderResponse start(Long schoolId, Long userId, Long feeInvoiceId);

    PaymentOrderResponse verify(Long schoolId, Long userId, Long orderId, VerifyPaymentRequest request);

    PaymentOrderResponse refresh(Long schoolId, Long userId, Long orderId);
}
