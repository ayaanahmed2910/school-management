package com.school.management.student.controller;

import com.school.management.student.dto.CreateStudentRequest;
import com.school.management.student.dto.StudentResponse;
import com.school.management.student.service.StudentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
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
    public StudentResponse create(@PathVariable Long schoolId,
                                  @Valid @RequestBody CreateStudentRequest request) {
        return studentService.create(schoolId, request);
    }

    // staff only: students must not see other students' guardian phone numbers
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN','TEACHER','ACCOUNTANT') and @schoolAccess.canAccess(#schoolId)")
    @GetMapping
    public List<StudentResponse> list(@PathVariable Long schoolId) {
        return studentService.list(schoolId);
    }

    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN','TEACHER','ACCOUNTANT') and @schoolAccess.canAccess(#schoolId)")
    @GetMapping("/{id}")
    public StudentResponse get(@PathVariable Long schoolId, @PathVariable Long id) {
        return studentService.get(schoolId, id);
    }
}
