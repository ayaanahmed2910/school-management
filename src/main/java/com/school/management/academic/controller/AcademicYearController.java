package com.school.management.academic.controller;

import com.school.management.academic.dto.AcademicYearRequest;
import com.school.management.academic.dto.AcademicYearResponse;
import com.school.management.academic.service.AcademicYearService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/schools/{schoolId}/academic-years")
@RequiredArgsConstructor
public class AcademicYearController {

    private final AcademicYearService academicYearService;

    @PreAuthorize("hasRole('SCHOOL_ADMIN') and @schoolAccess.canAccess(#schoolId)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AcademicYearResponse create(@PathVariable Long schoolId,
                                       @Valid @RequestBody AcademicYearRequest request) {
        return academicYearService.create(schoolId, request);
    }

    @PreAuthorize("@schoolAccess.canAccess(#schoolId)")
    @GetMapping
    public List<AcademicYearResponse> list(@PathVariable Long schoolId) {
        return academicYearService.list(schoolId);
    }

    @PreAuthorize("hasRole('SCHOOL_ADMIN') and @schoolAccess.canAccess(#schoolId)")
    @PostMapping("/{yearId}/make-current")
    public AcademicYearResponse makeCurrent(@PathVariable Long schoolId, @PathVariable Long yearId) {
        return academicYearService.makeCurrent(schoolId, yearId);
    }
}
