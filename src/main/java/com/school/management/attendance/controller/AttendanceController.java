package com.school.management.attendance.controller;

import com.school.management.attendance.dto.AttendanceRow;
import com.school.management.attendance.dto.AttendanceSheetRequest;
import com.school.management.attendance.dto.AttendanceSummaryRow;
import com.school.management.attendance.service.AttendanceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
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
    public ResponseEntity<List<AttendanceRow>> saveSheet(@PathVariable Long schoolId,
                                                         @AuthenticationPrincipal Jwt jwt,
                                                         @Valid @RequestBody AttendanceSheetRequest request) {
        Long userId = Long.valueOf(jwt.getSubject());   // we put the user id in "sub" at login
        String role = jwt.getClaimAsString("role");
        return ResponseEntity.ok(attendanceService.saveSheet(schoolId, userId, role, request));
    }

    // e.g. GET /api/schools/1/attendance?classId=3&yearId=2&date=2026-12-21
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN','PRINCIPAL','TEACHER') and @schoolAccess.canAccess(#schoolId) and @teacherAccess.toClass(#classId, #yearId)")
    @GetMapping
    public ResponseEntity<List<AttendanceRow>> sheet(@PathVariable Long schoolId,
                                                     @RequestParam Long classId,
                                                     @RequestParam Long yearId,
                                                     @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(attendanceService.sheet(schoolId, classId, yearId, date));
    }

    // e.g. GET /api/schools/1/attendance/summary?classId=3&yearId=2
    //      (optional: &from=2026-12-01&to=2026-12-31)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN','PRINCIPAL','TEACHER') and @schoolAccess.canAccess(#schoolId) and @teacherAccess.toClass(#classId, #yearId)")
    @GetMapping("/summary")
    public ResponseEntity<List<AttendanceSummaryRow>> summary(@PathVariable Long schoolId,
                                                              @RequestParam Long classId,
                                                              @RequestParam Long yearId,
                                                              @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                                              @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(attendanceService.summary(schoolId, classId, yearId, from, to));
    }
}
