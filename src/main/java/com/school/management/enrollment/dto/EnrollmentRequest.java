package com.school.management.enrollment.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record EnrollmentRequest(@NotNull Long studentId,
                                @NotNull Long schoolClassId,
                                @NotNull Long academicYearId,
                                @Positive Integer rollNo) {   // optional: null = automatic
}
