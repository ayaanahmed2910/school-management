package com.school.management.exam.controller;

import com.school.management.exam.dto.MarkRow;
import com.school.management.exam.dto.MarkSheetRequest;
import com.school.management.exam.service.MarkService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// e.g. /api/schools/1/exams/4/subjects/9/marks
@RestController
@RequestMapping("/api/schools/{schoolId}/exams/{examId}/subjects/{examSubjectId}/marks")
@RequiredArgsConstructor
public class MarkController {

    private final MarkService markService;

    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN','TEACHER') and @schoolAccess.canAccess(#schoolId)")
    @PutMapping
    public ResponseEntity<List<MarkRow>> saveMarks(@PathVariable Long schoolId, @PathVariable Long examId,
                                                   @PathVariable Long examSubjectId,
                                                   @AuthenticationPrincipal Jwt jwt,
                                                   @Valid @RequestBody MarkSheetRequest request) {
        return ResponseEntity.ok(markService.saveMarks(schoolId, examId, examSubjectId,
                Long.valueOf(jwt.getSubject()), jwt.getClaimAsString("role"), request));
    }

    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN','PRINCIPAL','TEACHER') and @schoolAccess.canAccess(#schoolId) and @teacherAccess.toExam(#examId)")
    @GetMapping
    public ResponseEntity<List<MarkRow>> marks(@PathVariable Long schoolId, @PathVariable Long examId,
                                               @PathVariable Long examSubjectId) {
        return ResponseEntity.ok(markService.marks(schoolId, examId, examSubjectId));
    }
}
