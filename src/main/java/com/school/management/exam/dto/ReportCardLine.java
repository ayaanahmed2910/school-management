package com.school.management.exam.dto;

import java.math.BigDecimal;

// status: PASS, FAIL, ABSENT or PENDING (no marks yet)
public record ReportCardLine(String subjectName, BigDecimal maxMarks, BigDecimal passMarks,
                             BigDecimal marksObtained, boolean absent, String grade, String status) {
}
