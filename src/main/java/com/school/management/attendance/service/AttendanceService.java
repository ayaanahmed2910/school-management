package com.school.management.attendance.service;

import com.school.management.attendance.dto.AttendanceRow;
import com.school.management.attendance.dto.AttendanceSheetRequest;
import com.school.management.attendance.dto.AttendanceSummaryRow;

import java.time.LocalDate;
import java.util.List;

public interface AttendanceService {

    List<AttendanceRow> saveSheet(Long schoolId, Long userId, String role, AttendanceSheetRequest request);

    // the whole class for one day; unmarked students show status = null
    List<AttendanceRow> sheet(Long schoolId, Long classId, Long yearId, LocalDate date);

    List<AttendanceSummaryRow> summary(Long schoolId, Long classId, Long yearId,
                                       LocalDate from, LocalDate to);
}
