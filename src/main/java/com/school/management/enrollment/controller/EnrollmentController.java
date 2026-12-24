package com.school.management.enrollment.controller;

import com.school.management.enrollment.dto.EnrollmentRequest;
import com.school.management.enrollment.dto.EnrollmentResponse;
import com.school.management.enrollment.service.EnrollmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/schools/{schoolId}/enrollments")
@RequiredArgsConstructor
public class EnrollmentController {

    private final EnrollmentService enrollmentService;

    @PreAuthorize("hasRole('SCHOOL_ADMIN') and @schoolAccess.canAccess(#schoolId)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<EnrollmentResponse> enroll(@PathVariable Long schoolId,
                                                     @Valid @RequestBody EnrollmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(enrollmentService.enroll(schoolId, request));
    }

    // e.g. GET /api/schools/1/enrollments?classId=3&yearId=2
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN','PRINCIPAL','TEACHER','ACCOUNTANT') and @schoolAccess.canAccess(#schoolId) and @teacherAccess.toClass(#classId, #yearId)")
    @GetMapping
    public ResponseEntity<List<EnrollmentResponse>> roster(@PathVariable Long schoolId,
                                                           @RequestParam Long classId,
                                                           @RequestParam Long yearId) {
        return ResponseEntity.ok(enrollmentService.roster(schoolId, classId, yearId));
    }
}
