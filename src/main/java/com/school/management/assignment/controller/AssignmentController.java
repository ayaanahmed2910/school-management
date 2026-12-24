package com.school.management.assignment.controller;

import com.school.management.assignment.dto.*;
import com.school.management.assignment.service.AssignmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/schools/{schoolId}")
@RequiredArgsConstructor
public class AssignmentController {

    private final AssignmentService assignmentService;

    @PreAuthorize("hasRole('SCHOOL_ADMIN') and @schoolAccess.canAccess(#schoolId)")
    @PostMapping("/class-teachers")
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<ClassTeacherResponse> assignClassTeacher(@PathVariable Long schoolId,
                                                                   @Valid @RequestBody ClassTeacherRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(assignmentService.assignClassTeacher(schoolId, request));
    }

    // e.g. GET /api/schools/1/class-teachers?yearId=2
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN','PRINCIPAL','TEACHER','ACCOUNTANT') and @schoolAccess.canAccess(#schoolId)")
    @GetMapping("/class-teachers")
    public ResponseEntity<List<ClassTeacherResponse>> classTeachers(@PathVariable Long schoolId,
                                                                    @RequestParam Long yearId) {
        return ResponseEntity.ok(assignmentService.classTeachers(schoolId, yearId));
    }

    @PreAuthorize("hasRole('SCHOOL_ADMIN') and @schoolAccess.canAccess(#schoolId)")
    @PostMapping("/teaching-assignments")
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<TeachingAssignmentResponse> assignSubject(@PathVariable Long schoolId,
                                                                    @Valid @RequestBody TeachingAssignmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(assignmentService.assignSubject(schoolId, request));
    }

    // e.g. GET /api/schools/1/teaching-assignments?classId=3&yearId=2
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN','PRINCIPAL','TEACHER','ACCOUNTANT') and @schoolAccess.canAccess(#schoolId)")
    @GetMapping("/teaching-assignments")
    public ResponseEntity<List<TeachingAssignmentResponse>> teachingAssignments(@PathVariable Long schoolId,
                                                                                @RequestParam Long classId,
                                                                                @RequestParam Long yearId) {
        return ResponseEntity.ok(assignmentService.teachingAssignments(schoolId, classId, yearId));
    }
}
