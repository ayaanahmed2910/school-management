package com.school.management.exam.dto;

import java.math.BigDecimal;
import java.util.List;

// result: PASS, FAIL or INCOMPLETE. remark: written by the principal, or null
public record ReportCard(String studentName, String admissionNo, int rollNo,
                         String className, String academicYearName, String examName,
                         List<ReportCardLine> subjects,
                         BigDecimal totalObtained, BigDecimal totalMax, BigDecimal percent,
                         String grade, String result, String remark) {
}
