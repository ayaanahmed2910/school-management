package com.school.management.academic.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record GradeScaleRequest(@NotBlank @Size(max = 5) String grade,
                                @NotNull @DecimalMin("0.00") @DecimalMax("100.00")
                                BigDecimal minPercent) {
}
