package com.school.management.academic.controller;

import com.school.management.academic.dto.GradeLookupResponse;
import com.school.management.academic.dto.GradeScaleRequest;
import com.school.management.academic.dto.GradeScaleResponse;
import com.school.management.academic.service.GradeScaleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/schools/{schoolId}/grade-scales")
@RequiredArgsConstructor
public class GradeScaleController {

    private final GradeScaleService gradeScaleService;

    @PreAuthorize("hasRole('SCHOOL_ADMIN') and @schoolAccess.canAccess(#schoolId)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<GradeScaleResponse> create(@PathVariable Long schoolId,
                                                     @Valid @RequestBody GradeScaleRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(gradeScaleService.create(schoolId, request));
    }

    @PreAuthorize("@schoolAccess.canAccess(#schoolId)")
    @GetMapping
    public ResponseEntity<List<GradeScaleResponse>> list(@PathVariable Long schoolId) {
        return ResponseEntity.ok(gradeScaleService.list(schoolId));
    }

    // e.g. GET /api/schools/1/grade-scales/lookup?percent=85.5  ->  {"grade":"A"}
    @PreAuthorize("@schoolAccess.canAccess(#schoolId)")
    @GetMapping("/lookup")
    public ResponseEntity<GradeLookupResponse> lookup(@PathVariable Long schoolId, @RequestParam BigDecimal percent) {
        return ResponseEntity.ok(new GradeLookupResponse(gradeScaleService.gradeFor(schoolId, percent)));
    }
}
