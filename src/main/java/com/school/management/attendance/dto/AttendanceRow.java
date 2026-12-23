package com.school.management.attendance.dto;

import com.school.management.attendance.entity.AttendanceStatus;

// status is null when the student is not marked yet
public record AttendanceRow(Long enrollmentId, int rollNo, String studentName, AttendanceStatus status) {
}
