package com.school.management.fee.controller;

import com.school.management.fee.dto.PaymentRequest;
import com.school.management.fee.dto.PaymentResponse;
import com.school.management.fee.dto.ReversalRequest;
import com.school.management.fee.service.PaymentService;
import com.school.management.fee.service.ReceiptService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/schools/{schoolId}/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;
    private final ReceiptService receiptService;

    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN','ACCOUNTANT') and @schoolAccess.canAccess(#schoolId)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<PaymentResponse> record(@PathVariable Long schoolId, @AuthenticationPrincipal Jwt jwt,
                                                  @Valid @RequestBody PaymentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(paymentService.record(schoolId, Long.valueOf(jwt.getSubject()), request));
    }

    // e.g. POST /api/schools/1/payments/15/reverse   {"reason":"Wrong student"}
    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN','ACCOUNTANT') and @schoolAccess.canAccess(#schoolId)")
    @PostMapping("/{paymentId}/reverse")
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<PaymentResponse> reverse(@PathVariable Long schoolId, @PathVariable Long paymentId,
                                                   @AuthenticationPrincipal Jwt jwt,
                                                   @Valid @RequestBody ReversalRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(paymentService.reverse(schoolId, Long.valueOf(jwt.getSubject()), paymentId, request));
    }

    // e.g. GET /api/schools/1/payments?feeInvoiceId=7
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN','PRINCIPAL','ACCOUNTANT','STUDENT','PARENT') and @schoolAccess.canAccess(#schoolId) and @feeAccess.toBill(#schoolId, #feeInvoiceId)")
    @GetMapping
    public ResponseEntity<List<PaymentResponse>> history(@PathVariable Long schoolId, @RequestParam Long feeInvoiceId) {
        return ResponseEntity.ok(paymentService.history(schoolId, feeInvoiceId));
    }

    // the receipt as a PDF file
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN','PRINCIPAL','ACCOUNTANT','STUDENT','PARENT') and @schoolAccess.canAccess(#schoolId) and @feeAccess.toPayment(#schoolId, #paymentId)")
    @GetMapping(value = "/{paymentId}/receipt", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> receipt(@PathVariable Long schoolId, @PathVariable Long paymentId) {
        return ResponseEntity.ok(receiptService.pdf(schoolId, paymentId));
    }
}
