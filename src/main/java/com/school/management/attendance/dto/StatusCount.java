package com.school.management.attendance.dto;

import com.school.management.attendance.entity.AttendanceStatus;

// one result line of the GROUP BY query, e.g. (enrollment 7, ABSENT, 3 days)
public interface StatusCount {
    Long getEnrollmentId();
    AttendanceStatus getStatus();
    Long getTotal();
}
