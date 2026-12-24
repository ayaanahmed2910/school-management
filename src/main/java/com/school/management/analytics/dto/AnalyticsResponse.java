package com.school.management.analytics.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

// The charts of the current school year. yearName is null when no year is set.
public record AnalyticsResponse(String yearName, List<AttendanceMonth> attendance,
                                List<ExamResult> exams, List<FeeMonth> fees) {

    // month = its first day. percent = present and late, of all marked days
    public record AttendanceMonth(LocalDate month, BigDecimal percent, long markedDays) {
    }

    // students = those with all marks entered
    public record ExamResult(String examName, long students, long passed) {
    }

    public record FeeMonth(LocalDate month, BigDecimal collected) {
    }
}
