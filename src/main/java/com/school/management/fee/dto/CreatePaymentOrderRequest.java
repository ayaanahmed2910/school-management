package com.school.management.fee.dto;

import jakarta.validation.constraints.NotNull;

// No amount here on purpose: the backend works out the balance itself
public record CreatePaymentOrderRequest(@NotNull Long feeInvoiceId) {
}
