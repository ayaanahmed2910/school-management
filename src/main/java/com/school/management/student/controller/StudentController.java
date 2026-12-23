package com.school.management.student.controller;

import com.school.management.student.dto.CreateStudentRequest;
import com.school.management.student.dto.StudentResponse;
import com.school.management.student.service.StudentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/schools/{schoolId}/students")
@RequiredArgsConstructor
public class StudentController {

    private final StudentService studentService;

    @PreAuthorize("hasRole('SCHOOL_ADMIN') and @schoolAccess.canAccess(#schoolId)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<StudentResponse> create(@PathVariable Long schoolId,
                                                  @Valid @RequestBody CreateStudentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(studentService.create(schoolId, request));
    }

    // staff only: students must not see other students' guardian phone numbers
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN','TEACHER','ACCOUNTANT') and @schoolAccess.canAccess(#schoolId)")
    @GetMapping
    public ResponseEntity<List<StudentResponse>> list(@PathVariable Long schoolId) {
        return ResponseEntity.ok(studentService.list(schoolId));
    }

    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN','TEACHER','ACCOUNTANT') and @schoolAccess.canAccess(#schoolId)")
    @GetMapping("/{id}")
    public ResponseEntity<StudentResponse> get(@PathVariable Long schoolId, @PathVariable Long id) {
        return ResponseEntity.ok(studentService.get(schoolId, id));
    }
}
