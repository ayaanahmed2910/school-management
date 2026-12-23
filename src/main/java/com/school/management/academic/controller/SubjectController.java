package com.school.management.academic.controller;

import com.school.management.academic.dto.SubjectRequest;
import com.school.management.academic.dto.SubjectResponse;
import com.school.management.academic.dto.SubjectUpdateRequest;
import com.school.management.academic.service.SubjectService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/schools/{schoolId}/subjects")
@RequiredArgsConstructor
public class SubjectController {

    private final SubjectService subjectService;

    @PreAuthorize("hasRole('SCHOOL_ADMIN') and @schoolAccess.canAccess(#schoolId)")
    @PostMapping
    public ResponseEntity<SubjectResponse> create(@PathVariable Long schoolId,
                                                  @Valid @RequestBody SubjectRequest request) {
        SubjectResponse created = subjectService.create(schoolId, request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PreAuthorize("@schoolAccess.canAccess(#schoolId)")
    @GetMapping
    public List<SubjectResponse> list(@PathVariable Long schoolId) {
        return subjectService.list(schoolId);
    }

    @PreAuthorize("@schoolAccess.canAccess(#schoolId)")
    @GetMapping("/{id}")
    public SubjectResponse get(@PathVariable Long schoolId, @PathVariable Long id) {
        return subjectService.get(schoolId, id);
    }

    @PreAuthorize("hasRole('SCHOOL_ADMIN') and @schoolAccess.canAccess(#schoolId)")
    @PutMapping("/{id}")
    public SubjectResponse update(@PathVariable Long schoolId, @PathVariable Long id,
                                  @Valid @RequestBody SubjectUpdateRequest request) {
        return subjectService.update(schoolId, id, request);
    }

    @PreAuthorize("hasRole('SCHOOL_ADMIN') and @schoolAccess.canAccess(#schoolId)")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long schoolId, @PathVariable Long id) {
        subjectService.delete(schoolId, id);
    }
}
