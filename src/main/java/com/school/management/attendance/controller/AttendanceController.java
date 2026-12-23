package com.school.management.attendance.controller;

import com.school.management.attendance.dto.AttendanceRow;
import com.school.management.attendance.dto.AttendanceSheetRequest;
import com.school.management.attendance.dto.AttendanceSummaryRow;
import com.school.management.attendance.service.AttendanceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/schools/{schoolId}/attendance")
@RequiredArgsConstructor
public class AttendanceController {

    private final AttendanceService attendanceService;

    // save (or correct) one day's sheet for one class
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN','TEACHER') and @schoolAccess.canAccess(#schoolId)")
    @PutMapping
    public List<AttendanceRow> saveSheet(@PathVariable Long schoolId,
                                         @AuthenticationPrincipal Jwt jwt,
                                         @Valid @RequestBody AttendanceSheetRequest request) {
        Long userId = Long.valueOf(jwt.getSubject());   // we put the user id in "sub" at login
        String role = jwt.getClaimAsString("role");
        return attendanceService.saveSheet(schoolId, userId, role, request);
    }

    // e.g. GET /api/schools/1/attendance?classId=3&yearId=2&date=2026-12-21
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN','TEACHER') and @schoolAccess.canAccess(#schoolId)")
    @GetMapping
    public List<AttendanceRow> sheet(@PathVariable Long schoolId,
                                     @RequestParam Long classId,
                                     @RequestParam Long yearId,
                                     @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return attendanceService.sheet(schoolId, classId, yearId, date);
    }

    // e.g. GET /api/schools/1/attendance/summary?classId=3&yearId=2
    //      (optional: &from=2026-12-01&to=2026-12-31)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN','TEACHER') and @schoolAccess.canAccess(#schoolId)")
    @GetMapping("/summary")
    public List<AttendanceSummaryRow> summary(@PathVariable Long schoolId,
                                              @RequestParam Long classId,
                                              @RequestParam Long yearId,
                                              @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                              @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return attendanceService.summary(schoolId, classId, yearId, from, to);
    }
}
