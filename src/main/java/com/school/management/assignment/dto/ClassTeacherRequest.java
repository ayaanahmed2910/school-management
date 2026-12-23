package com.school.management.assignment.dto;

import jakarta.validation.constraints.NotNull;

public record ClassTeacherRequest(@NotNull Long teacherId,
                                  @NotNull Long schoolClassId,
                                  @NotNull Long academicYearId) {
}
