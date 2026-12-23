package com.school.management.fee.dto;

import com.school.management.fee.entity.PaymentMethod;

import java.math.BigDecimal;
import java.time.LocalDate;

// reversalOfId is set only on a reversal row
public record PaymentResponse(Long id, Long feeInvoiceId, BigDecimal amount, LocalDate paidOn,
                              PaymentMethod method, String reference, Long reversalOfId,
                              String note, String receivedBy) {
}
