package com.school.management.fee.controller;

import com.school.management.fee.dto.FeeInvoiceResponse;
import com.school.management.fee.dto.GenerateInvoicesRequest;
import com.school.management.fee.dto.GenerateInvoicesResponse;
import com.school.management.fee.service.FeeInvoiceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/schools/{schoolId}/fee-invoices")
@RequiredArgsConstructor
public class FeeInvoiceController {

    private final FeeInvoiceService feeInvoiceService;

    // the "make bills" button
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN','ACCOUNTANT') and @schoolAccess.canAccess(#schoolId)")
    @PostMapping("/generate")
    public ResponseEntity<GenerateInvoicesResponse> generate(@PathVariable Long schoolId,
                                                             @Valid @RequestBody GenerateInvoicesRequest request) {
        return ResponseEntity.ok(feeInvoiceService.generate(schoolId, request));
    }

    // e.g. GET /api/schools/1/fee-invoices?enrollmentId=12
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN','PRINCIPAL','ACCOUNTANT') and @schoolAccess.canAccess(#schoolId)")
    @GetMapping
    public ResponseEntity<List<FeeInvoiceResponse>> forStudent(@PathVariable Long schoolId, @RequestParam Long enrollmentId) {
        return ResponseEntity.ok(feeInvoiceService.forStudent(schoolId, enrollmentId));
    }

    // e.g. GET /api/schools/1/fee-invoices/dues?termId=2&classId=3
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN','PRINCIPAL','ACCOUNTANT') and @schoolAccess.canAccess(#schoolId)")
    @GetMapping("/dues")
    public ResponseEntity<List<FeeInvoiceResponse>> dues(@PathVariable Long schoolId,
                                                         @RequestParam Long termId, @RequestParam Long classId) {
        return ResponseEntity.ok(feeInvoiceService.dues(schoolId, termId, classId));
    }
}
