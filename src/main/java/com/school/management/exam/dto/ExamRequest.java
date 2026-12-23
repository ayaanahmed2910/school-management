package com.school.management.exam.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ExamRequest(@NotBlank @Size(max = 100) String name,
                          @NotNull Long schoolClassId,
                          @NotNull Long academicYearId,
                          @NotNull LocalDate startDate,
                          @NotEmpty List<@Valid SubjectLine> subjects) {

    // one subject of the exam, e.g. Maths: out of 100, pass at 35
    public record SubjectLine(@NotNull Long subjectId,
                              @NotNull @Positive BigDecimal maxMarks,
                              @NotNull @PositiveOrZero BigDecimal passMarks) {
    }
}
