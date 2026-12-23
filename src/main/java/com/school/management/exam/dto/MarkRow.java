package com.school.management.exam.dto;

import java.math.BigDecimal;

// marksObtained and passed are null when no marks are entered yet
public record MarkRow(Long enrollmentId, int rollNo, String studentName,
                      BigDecimal marksObtained, boolean absent, Boolean passed) {
}
