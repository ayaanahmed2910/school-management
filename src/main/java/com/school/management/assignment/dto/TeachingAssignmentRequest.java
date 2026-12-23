package com.school.management.assignment.dto;

import jakarta.validation.constraints.NotNull;

public record TeachingAssignmentRequest(@NotNull Long teacherId,
                                        @NotNull Long schoolClassId,
                                        @NotNull Long subjectId,
                                        @NotNull Long academicYearId) {
}
