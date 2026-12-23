package com.school.management.exam.dto;

import java.math.BigDecimal;

public record ExamSubjectResponse(Long id, Long subjectId, String subjectName,
                                  BigDecimal maxMarks, BigDecimal passMarks) {
}
