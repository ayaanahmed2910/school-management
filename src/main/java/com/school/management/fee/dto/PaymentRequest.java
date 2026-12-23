package com.school.management.fee.dto;

import com.school.management.fee.entity.PaymentMethod;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PaymentRequest(@NotNull Long feeInvoiceId,
                             @NotNull @Positive @Digits(integer = 8, fraction = 2) BigDecimal amount,
                             @NotNull LocalDate paidOn,
                             @NotNull PaymentMethod method,
                             @Size(max = 100) String reference) {
}
