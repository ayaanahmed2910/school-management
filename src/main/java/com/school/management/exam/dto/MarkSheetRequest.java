package com.school.management.exam.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.util.List;

public record MarkSheetRequest(@NotEmpty List<@Valid Entry> entries) {

    // one line: which student, their marks, or absent
    public record Entry(@NotNull Long enrollmentId,
                        @PositiveOrZero BigDecimal marksObtained,
                        boolean absent) {
    }
}
