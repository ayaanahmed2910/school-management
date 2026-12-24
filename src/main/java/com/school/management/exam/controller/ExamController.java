package com.school.management.exam.controller;

import com.school.management.exam.dto.ExamRequest;
import com.school.management.exam.dto.ExamResponse;
import com.school.management.exam.service.ExamService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/schools/{schoolId}/exams")
@RequiredArgsConstructor
public class ExamController {

    private final ExamService examService;

    @PreAuthorize("hasRole('SCHOOL_ADMIN') and @schoolAccess.canAccess(#schoolId)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<ExamResponse> create(@PathVariable Long schoolId, @Valid @RequestBody ExamRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(examService.create(schoolId, request));
    }

    // e.g. GET /api/schools/1/exams?classId=3&yearId=2
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN','PRINCIPAL','TEACHER') and @schoolAccess.canAccess(#schoolId) and @teacherAccess.toClass(#classId, #yearId)")
    @GetMapping
    public ResponseEntity<List<ExamResponse>> list(@PathVariable Long schoolId, @RequestParam Long classId, @RequestParam Long yearId) {
        return ResponseEntity.ok(examService.list(schoolId, classId, yearId));
    }

    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN','PRINCIPAL','TEACHER') and @schoolAccess.canAccess(#schoolId) and @teacherAccess.toExam(#examId)")
    @GetMapping("/{examId}")
    public ResponseEntity<ExamResponse> get(@PathVariable Long schoolId, @PathVariable Long examId) {
        return ResponseEntity.ok(examService.get(schoolId, examId));
    }
}
