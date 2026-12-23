package com.school.management.attendance.mapper;

import com.school.management.attendance.dto.AttendanceRow;
import com.school.management.attendance.dto.AttendanceSummaryRow;
import com.school.management.attendance.entity.AttendanceStatus;
import com.school.management.enrollment.entity.Enrollment;

import java.util.Map;

public class AttendanceMapper {
    private AttendanceMapper() {
    }

    // status is null when the student is not marked yet
    public static AttendanceRow toRow(Enrollment e, AttendanceStatus status) {
        return new AttendanceRow(e.getId(), e.getRollNo(),
                e.getStudent().getUser().getFullName(), status);
    }

    public static AttendanceSummaryRow toSummary(Enrollment e, Map<AttendanceStatus, Long> c) {
        long present = c.getOrDefault(AttendanceStatus.PRESENT, 0L);
        long absent = c.getOrDefault(AttendanceStatus.ABSENT, 0L);
        long late = c.getOrDefault(AttendanceStatus.LATE, 0L);
        long leave = c.getOrDefault(AttendanceStatus.LEAVE, 0L);
        long total = present + absent + late + leave;

        // (present + late) / total * 100, rounded to 1 decimal, e.g. 66.7
        double percent = total == 0 ? 0.0 : Math.round((present + late) * 1000.0 / total) / 10.0;

        return new AttendanceSummaryRow(e.getId(), e.getRollNo(), e.getStudent().getUser().getFullName(),
                present, absent, late, leave, total, percent);
    }
}
