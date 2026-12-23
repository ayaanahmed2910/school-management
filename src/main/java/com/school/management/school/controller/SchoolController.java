package com.school.management.school.controller;

import com.school.management.school.dto.SchoolRequest;
import com.school.management.school.dto.SchoolResponse;
import com.school.management.school.dto.SchoolUpdateRequest;
import com.school.management.school.service.SchoolService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/schools")
@RequiredArgsConstructor
public class SchoolController {

    private final SchoolService schoolService;

    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @PostMapping
    public ResponseEntity<SchoolResponse> create(@Valid @RequestBody SchoolRequest request) {
        SchoolResponse created = schoolService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @GetMapping
    public ResponseEntity<List<SchoolResponse>> list() {
        return ResponseEntity.ok(schoolService.list());
    }

    @PreAuthorize("@schoolAccess.canAccess(#schoolId)")   // own school, or Super Admin
    @GetMapping("/{schoolId}")
    public ResponseEntity<SchoolResponse> get(@PathVariable Long schoolId) {
        return ResponseEntity.ok(schoolService.get(schoolId));
    }

    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @PutMapping("/{schoolId}")
    public ResponseEntity<SchoolResponse> update(@PathVariable Long schoolId,
                                                 @Valid @RequestBody SchoolUpdateRequest request) {
        return ResponseEntity.ok(schoolService.update(schoolId, request));
    }
}
