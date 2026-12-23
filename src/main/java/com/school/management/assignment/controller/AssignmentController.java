package com.school.management.assignment.controller;

import com.school.management.assignment.dto.*;
import com.school.management.assignment.service.AssignmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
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
    public ClassTeacherResponse assignClassTeacher(@PathVariable Long schoolId,
                                                   @Valid @RequestBody ClassTeacherRequest request) {
        return assignmentService.assignClassTeacher(schoolId, request);
    }

    // e.g. GET /api/schools/1/class-teachers?yearId=2
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN','TEACHER','ACCOUNTANT') and @schoolAccess.canAccess(#schoolId)")
    @GetMapping("/class-teachers")
    public List<ClassTeacherResponse> classTeachers(@PathVariable Long schoolId,
                                                    @RequestParam Long yearId) {
        return assignmentService.classTeachers(schoolId, yearId);
    }

    @PreAuthorize("hasRole('SCHOOL_ADMIN') and @schoolAccess.canAccess(#schoolId)")
    @PostMapping("/teaching-assignments")
    @ResponseStatus(HttpStatus.CREATED)
    public TeachingAssignmentResponse assignSubject(@PathVariable Long schoolId,
                                                    @Valid @RequestBody TeachingAssignmentRequest request) {
        return assignmentService.assignSubject(schoolId, request);
    }

    // e.g. GET /api/schools/1/teaching-assignments?classId=3&yearId=2
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN','TEACHER','ACCOUNTANT') and @schoolAccess.canAccess(#schoolId)")
    @GetMapping("/teaching-assignments")
    public List<TeachingAssignmentResponse> teachingAssignments(@PathVariable Long schoolId,
                                                                @RequestParam Long classId,
                                                                @RequestParam Long yearId) {
        return assignmentService.teachingAssignments(schoolId, classId, yearId);
    }
}
