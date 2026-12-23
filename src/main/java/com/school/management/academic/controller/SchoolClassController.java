package com.school.management.academic.controller;

import com.school.management.academic.dto.SchoolClassRequest;
import com.school.management.academic.dto.SchoolClassResponse;
import com.school.management.academic.service.SchoolClassService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/schools/{schoolId}/classes")
@RequiredArgsConstructor
public class SchoolClassController {

    private final SchoolClassService schoolClassService;

    @PreAuthorize("hasRole('SCHOOL_ADMIN') and @schoolAccess.canAccess(#schoolId)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SchoolClassResponse create(@PathVariable Long schoolId,
                                      @Valid @RequestBody SchoolClassRequest request) {
        return schoolClassService.create(schoolId, request);
    }

    @PreAuthorize("@schoolAccess.canAccess(#schoolId)")
    @GetMapping
    public List<SchoolClassResponse> list(@PathVariable Long schoolId) {
        return schoolClassService.list(schoolId);
    }
}
