package com.school.management.parent.controller;

import com.school.management.parent.dto.AddParentRequest;
import com.school.management.parent.dto.ParentResponse;
import com.school.management.parent.service.ParentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// The office manages the parents of one student
@RestController
@RequestMapping("/api/schools/{schoolId}/students/{studentId}/parents")
@RequiredArgsConstructor
public class StudentParentController {

    private final ParentService parentService;

    @PreAuthorize("hasRole('SCHOOL_ADMIN') and @schoolAccess.canAccess(#schoolId)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<ParentResponse> add(@PathVariable Long schoolId, @PathVariable Long studentId,
                                              @Valid @RequestBody AddParentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(parentService.add(schoolId, studentId, request));
    }

    @PreAuthorize("hasAnyRole('SCHOOL_ADMIN','PRINCIPAL') and @schoolAccess.canAccess(#schoolId)")
    @GetMapping
    public ResponseEntity<List<ParentResponse>> list(@PathVariable Long schoolId, @PathVariable Long studentId) {
        return ResponseEntity.ok(parentService.parentsOf(schoolId, studentId));
    }

    @PreAuthorize("hasRole('SCHOOL_ADMIN') and @schoolAccess.canAccess(#schoolId)")
    @DeleteMapping("/{parentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public ResponseEntity<Void> remove(@PathVariable Long schoolId, @PathVariable Long studentId,
                                       @PathVariable Long parentId) {
        parentService.remove(schoolId, studentId, parentId);
        return ResponseEntity.noContent().build();
    }
}
