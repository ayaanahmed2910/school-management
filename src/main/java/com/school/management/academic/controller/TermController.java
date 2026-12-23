package com.school.management.academic.controller;

import com.school.management.academic.dto.TermRequest;
import com.school.management.academic.dto.TermResponse;
import com.school.management.academic.service.TermService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/schools/{schoolId}/academic-years/{yearId}/terms")
@RequiredArgsConstructor
public class TermController {

    private final TermService termService;

    @PreAuthorize("hasRole('SCHOOL_ADMIN') and @schoolAccess.canAccess(#schoolId)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<TermResponse> create(@PathVariable Long schoolId, @PathVariable Long yearId,
                                               @Valid @RequestBody TermRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(termService.create(schoolId, yearId, request));
    }

    @PreAuthorize("@schoolAccess.canAccess(#schoolId)")
    @GetMapping
    public ResponseEntity<List<TermResponse>> list(@PathVariable Long schoolId, @PathVariable Long yearId) {
        return ResponseEntity.ok(termService.list(schoolId, yearId));
    }
}
