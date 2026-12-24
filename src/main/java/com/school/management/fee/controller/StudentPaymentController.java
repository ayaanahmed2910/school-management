package com.school.management.fee.controller;

import com.school.management.fee.dto.CreatePaymentOrderRequest;
import com.school.management.fee.dto.PaymentOrderResponse;
import com.school.management.fee.dto.VerifyPaymentRequest;
import com.school.management.fee.service.OnlinePaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

// A student pays their OWN bills online. The user id always comes from the token.
@RestController
@RequestMapping("/api/schools/{schoolId}/students/me/payment-orders")
@RequiredArgsConstructor
public class StudentPaymentController {

    private final OnlinePaymentService onlinePaymentService;

    // e.g. POST /api/schools/1/students/me/payment-orders   {"feeInvoiceId":7}
    @PreAuthorize("hasRole('STUDENT') and @schoolAccess.canAccess(#schoolId)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<PaymentOrderResponse> start(@PathVariable Long schoolId, @AuthenticationPrincipal Jwt jwt,
                                                      @Valid @RequestBody CreatePaymentOrderRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(onlinePaymentService.start(schoolId, Long.valueOf(jwt.getSubject()), request.feeInvoiceId()));
    }

    @PreAuthorize("hasRole('STUDENT') and @schoolAccess.canAccess(#schoolId)")
    @PostMapping("/{orderId}/verify")
    public ResponseEntity<PaymentOrderResponse> verify(@PathVariable Long schoolId, @PathVariable Long orderId,
                                                       @AuthenticationPrincipal Jwt jwt,
                                                       @Valid @RequestBody VerifyPaymentRequest request) {
        return ResponseEntity.ok(onlinePaymentService.verify(schoolId, Long.valueOf(jwt.getSubject()), orderId, request));
    }

    @PreAuthorize("hasRole('STUDENT') and @schoolAccess.canAccess(#schoolId)")
    @PostMapping("/{orderId}/refresh")
    public ResponseEntity<PaymentOrderResponse> refresh(@PathVariable Long schoolId, @PathVariable Long orderId,
                                                        @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(onlinePaymentService.refresh(schoolId, Long.valueOf(jwt.getSubject()), orderId));
    }
}
