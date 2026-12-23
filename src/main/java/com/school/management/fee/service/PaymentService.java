package com.school.management.fee.service;

import com.school.management.fee.dto.PaymentRequest;
import com.school.management.fee.dto.PaymentResponse;
import com.school.management.fee.dto.ReversalRequest;

import java.util.List;

public interface PaymentService {

    PaymentResponse record(Long schoolId, Long userId, PaymentRequest request);

    // a mistake is fixed by ADDING a negative row, never by editing or deleting
    PaymentResponse reverse(Long schoolId, Long userId, Long paymentId, ReversalRequest request);

    // payment history of one bill
    List<PaymentResponse> history(Long schoolId, Long feeInvoiceId);
}
