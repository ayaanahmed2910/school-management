package com.school.management.attendance.dto;

import com.school.management.attendance.entity.AttendanceStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.List;

public record AttendanceSheetRequest(@NotNull Long schoolClassId,
                                     @NotNull Long academicYearId,
                                     @NotNull LocalDate date,
                                     @NotEmpty List<@Valid Entry> entries) {

    // one line of the sheet: which student (enrollment) and their status
    public record Entry(@NotNull Long enrollmentId, @NotNull AttendanceStatus status) {
    }
}
