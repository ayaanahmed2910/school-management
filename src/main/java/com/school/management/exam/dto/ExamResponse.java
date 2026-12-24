package com.school.management.exam.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

// publishedAt = null: students and parents can not see the results yet
public record ExamResponse(Long id, String name, LocalDate startDate,
                           Long schoolClassId, String className,
                           Long academicYearId, String academicYearName,
                           List<ExamSubjectResponse> subjects,
                           Instant publishedAt) {
}
