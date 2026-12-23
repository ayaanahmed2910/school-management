package com.school.management.fee.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

// used to change the price later
public record FeeAmountUpdateRequest(@NotNull @Positive @Digits(integer = 8, fraction = 2) BigDecimal amountPerTerm) {
}
