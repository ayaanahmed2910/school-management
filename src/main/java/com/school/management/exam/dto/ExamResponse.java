package com.school.management.exam.dto;

import java.time.LocalDate;
import java.util.List;

public record ExamResponse(Long id, String name, LocalDate startDate,
                           Long schoolClassId, String className,
                           Long academicYearId, String academicYearName,
                           List<ExamSubjectResponse> subjects) {
}
