package com.school.management.fee.controller;

import com.school.management.fee.dto.FeeAmountUpdateRequest;
import com.school.management.fee.dto.FeeStructureRequest;
import com.school.management.fee.dto.FeeStructureResponse;
import com.school.management.fee.service.FeeStructureService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/schools/{schoolId}/fee-structures")
@RequiredArgsConstructor
public class FeeStructureController {

    private final FeeStructureService feeStructureService;

    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN','ACCOUNTANT') and @schoolAccess.canAccess(#schoolId)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<FeeStructureResponse> create(@PathVariable Long schoolId, @Valid @RequestBody FeeStructureRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(feeStructureService.create(schoolId, request));
    }

    // e.g. GET /api/schools/1/fee-structures?classId=3&yearId=2
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN','PRINCIPAL','ACCOUNTANT') and @schoolAccess.canAccess(#schoolId)")
    @GetMapping
    public ResponseEntity<List<FeeStructureResponse>> list(@PathVariable Long schoolId,
                                                           @RequestParam Long classId, @RequestParam Long yearId) {
        return ResponseEntity.ok(feeStructureService.list(schoolId, classId, yearId));
    }

    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN','ACCOUNTANT') and @schoolAccess.canAccess(#schoolId)")
    @PutMapping("/{id}")
    public ResponseEntity<FeeStructureResponse> updateAmount(@PathVariable Long schoolId, @PathVariable Long id,
                                                             @Valid @RequestBody FeeAmountUpdateRequest request) {
        return ResponseEntity.ok(feeStructureService.updateAmount(schoolId, id, request));
    }
}
