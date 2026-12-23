package com.school.management.teacher.controller;

import com.school.management.teacher.dto.CreateTeacherRequest;
import com.school.management.teacher.dto.TeacherResponse;
import com.school.management.teacher.service.TeacherService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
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
    public TeacherResponse create(@PathVariable Long schoolId,
                                  @Valid @RequestBody CreateTeacherRequest request) {
        return teacherService.create(schoolId, request);
    }

    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN','TEACHER','ACCOUNTANT') and @schoolAccess.canAccess(#schoolId)")
    @GetMapping
    public List<TeacherResponse> list(@PathVariable Long schoolId) {
        return teacherService.list(schoolId);
    }

    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN','TEACHER','ACCOUNTANT') and @schoolAccess.canAccess(#schoolId)")
    @GetMapping("/{id}")
    public TeacherResponse get(@PathVariable Long schoolId, @PathVariable Long id) {
        return teacherService.get(schoolId, id);
    }
}
