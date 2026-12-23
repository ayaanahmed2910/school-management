package com.school.management.fee.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record FeeStructureRequest(@NotNull Long schoolClassId,
                                  @NotNull Long academicYearId,
                                  @NotBlank @Size(max = 50) String feeType,
                                  @NotNull @Positive @Digits(integer = 8, fraction = 2) BigDecimal amountPerTerm) {
}
