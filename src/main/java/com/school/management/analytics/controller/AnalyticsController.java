package com.school.management.analytics.controller;

import com.school.management.analytics.dto.AnalyticsResponse;
import com.school.management.analytics.service.AnalyticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/schools/{schoolId}/analytics")
@RequiredArgsConstructor
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN','PRINCIPAL') and @schoolAccess.canAccess(#schoolId)")
    @GetMapping
    public ResponseEntity<AnalyticsResponse> currentYear(@PathVariable Long schoolId) {
        return ResponseEntity.ok(analyticsService.ofCurrentYear(schoolId));
    }
}
