package com.school.management.attendance.dto;

public record AttendanceSummaryRow(Long enrollmentId, int rollNo, String studentName,
                                   long present, long absent, long late, long leave,
                                   long totalDays, double percent) {
}
