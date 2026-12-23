package com.school.management.fee.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record GenerateInvoicesRequest(@NotNull Long termId,
                                      @NotNull Long schoolClassId,
                                      @NotNull LocalDate dueDate) {
}
