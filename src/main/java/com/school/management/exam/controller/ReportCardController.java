package com.school.management.exam.controller;

import com.school.management.exam.dto.ReportCard;
import com.school.management.exam.service.ReportCardPdf;
import com.school.management.exam.service.ReportCardService;
import com.school.management.school.service.SchoolService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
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
    private final SchoolService schoolService;

    // e.g. GET /api/schools/1/exams/4/report-cards/12   (12 = enrollment id)
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN','PRINCIPAL','TEACHER','STUDENT','PARENT') and @schoolAccess.canAccess(#schoolId) and @teacherAccess.toExam(#examId)")
    @GetMapping("/{enrollmentId}")
    public ResponseEntity<ReportCard> reportCard(@PathVariable Long schoolId, @PathVariable Long examId,
                                                 @PathVariable Long enrollmentId, @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(reportCardService.reportCard(schoolId, examId, enrollmentId,
                Long.valueOf(jwt.getSubject()), jwt.getClaimAsString("role")));
    }

    // the same report card as a PDF file, with the same rules
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN','PRINCIPAL','TEACHER','STUDENT','PARENT') and @schoolAccess.canAccess(#schoolId) and @teacherAccess.toExam(#examId)")
    @GetMapping(value = "/{enrollmentId}/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> pdf(@PathVariable Long schoolId, @PathVariable Long examId,
                                      @PathVariable Long enrollmentId, @AuthenticationPrincipal Jwt jwt) {
        ReportCard card = reportCardService.reportCard(schoolId, examId, enrollmentId,
                Long.valueOf(jwt.getSubject()), jwt.getClaimAsString("role"));
        return ResponseEntity.ok(ReportCardPdf.make(schoolService.get(schoolId).name(), card));
    }
}
