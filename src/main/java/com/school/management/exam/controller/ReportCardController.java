package com.school.management.exam.controller;

import com.school.management.exam.dto.ReportCard;
import com.school.management.exam.service.ReportCardService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/schools/{schoolId}/exams/{examId}/report-cards")
@RequiredArgsConstructor
public class ReportCardController {

    private final ReportCardService reportCardService;

    // e.g. GET /api/schools/1/exams/4/report-cards/12   (12 = enrollment id)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN','TEACHER','STUDENT') and @schoolAccess.canAccess(#schoolId)")
    @GetMapping("/{enrollmentId}")
    public ResponseEntity<ReportCard> reportCard(@PathVariable Long schoolId, @PathVariable Long examId,
                                                 @PathVariable Long enrollmentId, @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(reportCardService.reportCard(schoolId, examId, enrollmentId,
                Long.valueOf(jwt.getSubject()), jwt.getClaimAsString("role")));
    }
}
