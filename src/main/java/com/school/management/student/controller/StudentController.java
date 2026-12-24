package com.school.management.student.controller;

import com.school.management.student.dto.CreateStudentRequest;
import com.school.management.student.dto.StudentDashboardResponse;
import com.school.management.student.dto.StudentResponse;
import com.school.management.student.dto.UpdateStudentRequest;
import com.school.management.student.service.StudentDashboardService;
import com.school.management.student.service.StudentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/schools/{schoolId}/students")
@RequiredArgsConstructor
public class StudentController {

    private final StudentService studentService;
    private final StudentDashboardService studentDashboardService;

    @PreAuthorize("hasRole('SCHOOL_ADMIN') and @schoolAccess.canAccess(#schoolId)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<StudentResponse> create(@PathVariable Long schoolId,
                                                  @Valid @RequestBody CreateStudentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(studentService.create(schoolId, request));
    }

    // staff only: students must not see other students' guardian phone numbers
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN','PRINCIPAL','TEACHER','ACCOUNTANT') and @schoolAccess.canAccess(#schoolId)")
    @GetMapping
    public ResponseEntity<List<StudentResponse>> list(@PathVariable Long schoolId) {
        return ResponseEntity.ok(studentService.list(schoolId));
    }

    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN','PRINCIPAL','TEACHER','ACCOUNTANT') and @schoolAccess.canAccess(#schoolId) and @teacherAccess.toStudent(#schoolId, #id)")
    @GetMapping("/{id}")
    public ResponseEntity<StudentResponse> get(@PathVariable Long schoolId, @PathVariable Long id) {
        return ResponseEntity.ok(studentService.get(schoolId, id));
    }

    // "me" = the student who is logged in. The id comes from the token, never from the address.
    @PreAuthorize("hasRole('STUDENT') and @schoolAccess.canAccess(#schoolId)")
    @GetMapping("/me/dashboard")
    public ResponseEntity<StudentDashboardResponse> myDashboard(@PathVariable Long schoolId,
                                                                @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(studentDashboardService.dashboard(schoolId, Long.valueOf(jwt.getSubject())));
    }

    @PreAuthorize("hasRole('SCHOOL_ADMIN') and @schoolAccess.canAccess(#schoolId)")
    @PutMapping("/{id}")
    public ResponseEntity<StudentResponse> update(@PathVariable Long schoolId, @PathVariable Long id,
                                                  @Valid @RequestBody UpdateStudentRequest request) {
        return ResponseEntity.ok(studentService.update(schoolId, id, request));
    }
}
