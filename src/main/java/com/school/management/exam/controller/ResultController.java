package com.school.management.exam.controller;

import com.school.management.exam.dto.PublishResponse;
import com.school.management.exam.dto.RemarkRequest;
import com.school.management.exam.service.ResultService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

// The principal checks the results, writes remarks and publishes them.
// The school admin may do it too, for schools without a principal.
@RestController
@RequestMapping("/api/schools/{schoolId}/exams/{examId}")
@RequiredArgsConstructor
public class ResultController {

    private final ResultService resultService;

    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN','PRINCIPAL') and @schoolAccess.canAccess(#schoolId)")
    @PostMapping("/publish")
    public ResponseEntity<PublishResponse> publish(@PathVariable Long schoolId, @PathVariable Long examId) {
        return ResponseEntity.ok(resultService.publish(schoolId, examId));
    }

    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN','PRINCIPAL') and @schoolAccess.canAccess(#schoolId)")
    @PostMapping("/hide")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public ResponseEntity<Void> hide(@PathVariable Long schoolId, @PathVariable Long examId) {
        resultService.hide(schoolId, examId);
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN','PRINCIPAL') and @schoolAccess.canAccess(#schoolId)")
    @PutMapping("/report-cards/{enrollmentId}/remark")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public ResponseEntity<Void> saveRemark(@PathVariable Long schoolId, @PathVariable Long examId,
                                           @PathVariable Long enrollmentId, @AuthenticationPrincipal Jwt jwt,
                                           @Valid @RequestBody RemarkRequest request) {
        resultService.saveRemark(schoolId, examId, enrollmentId, Long.valueOf(jwt.getSubject()), request);
        return ResponseEntity.noContent().build();
    }
}
