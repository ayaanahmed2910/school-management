package com.school.management.email.controller;

import com.school.management.email.dto.EmailHistoryResponse;
import com.school.management.email.service.EmailService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/schools/{schoolId}/emails")
@RequiredArgsConstructor
public class EmailController {

    private final EmailService emailService;

    // the newest 200 emails
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN','PRINCIPAL') and @schoolAccess.canAccess(#schoolId)")
    @GetMapping
    public ResponseEntity<EmailHistoryResponse> history(@PathVariable Long schoolId) {
        return ResponseEntity.ok(emailService.history(schoolId));
    }

    @PreAuthorize("hasRole('SCHOOL_ADMIN') and @schoolAccess.canAccess(#schoolId)")
    @PostMapping("/{emailId}/retry")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public ResponseEntity<Void> retry(@PathVariable Long schoolId, @PathVariable Long emailId) {
        emailService.retry(schoolId, emailId);
        return ResponseEntity.noContent().build();
    }
}
