package com.school.management.teacher.controller;

import com.school.management.teacher.dto.CreateTeacherRequest;
import com.school.management.teacher.dto.TeacherResponse;
import com.school.management.teacher.dto.UpdateTeacherRequest;
import com.school.management.teacher.service.TeacherService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/schools/{schoolId}/teachers")
@RequiredArgsConstructor
public class TeacherController {

    private final TeacherService teacherService;

    @PreAuthorize("hasRole('SCHOOL_ADMIN') and @schoolAccess.canAccess(#schoolId)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<TeacherResponse> create(@PathVariable Long schoolId,
                                                  @Valid @RequestBody CreateTeacherRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(teacherService.create(schoolId, request));
    }

    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN','PRINCIPAL','TEACHER','ACCOUNTANT') and @schoolAccess.canAccess(#schoolId)")
    @GetMapping
    public ResponseEntity<List<TeacherResponse>> list(@PathVariable Long schoolId) {
        return ResponseEntity.ok(teacherService.list(schoolId));
    }

    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN','PRINCIPAL','TEACHER','ACCOUNTANT') and @schoolAccess.canAccess(#schoolId)")
    @GetMapping("/{id}")
    public ResponseEntity<TeacherResponse> get(@PathVariable Long schoolId, @PathVariable Long id) {
        return ResponseEntity.ok(teacherService.get(schoolId, id));
    }

    @PreAuthorize("hasRole('SCHOOL_ADMIN') and @schoolAccess.canAccess(#schoolId)")
    @PutMapping("/{id}")
    public ResponseEntity<TeacherResponse> update(@PathVariable Long schoolId, @PathVariable Long id,
                                                  @Valid @RequestBody UpdateTeacherRequest request) {
        return ResponseEntity.ok(teacherService.update(schoolId, id, request));
    }
}
