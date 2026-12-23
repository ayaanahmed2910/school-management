package com.school.management.fee.mapper;

import com.school.management.fee.dto.PaymentResponse;
import com.school.management.fee.entity.Payment;

public class PaymentMapper {
    private PaymentMapper() {
    }

    public static PaymentResponse toResponse(Payment p) {
        return new PaymentResponse(p.getId(), p.getFeeInvoice().getId(), p.getAmount(), p.getPaidOn(),
                p.getMethod(), p.getReference(),
                p.getReversalOf() == null ? null : p.getReversalOf().getId(),
                p.getNote(), p.getReceivedBy().getFullName());
    }
}
