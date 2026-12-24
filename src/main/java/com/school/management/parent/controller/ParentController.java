package com.school.management.parent.controller;

import com.school.management.parent.dto.ChildResponse;
import com.school.management.parent.service.ParentService;
import com.school.management.student.dto.StudentDashboardResponse;
import com.school.management.student.service.StudentDashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// "me" = the parent who is logged in. The id comes from the token, never from the address.
@RestController
@RequestMapping("/api/schools/{schoolId}/parents/me/children")
@RequiredArgsConstructor
public class ParentController {

    private final ParentService parentService;
    private final StudentDashboardService studentDashboardService;

    @PreAuthorize("hasRole('PARENT') and @schoolAccess.canAccess(#schoolId)")
    @GetMapping
    public ResponseEntity<List<ChildResponse>> myChildren(@PathVariable Long schoolId, @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(parentService.childrenOf(schoolId, Long.valueOf(jwt.getSubject())));
    }

    // the service checks that this student is really a child of this parent
    @PreAuthorize("hasRole('PARENT') and @schoolAccess.canAccess(#schoolId)")
    @GetMapping("/{studentId}/dashboard")
    public ResponseEntity<StudentDashboardResponse> childDashboard(@PathVariable Long schoolId, @PathVariable Long studentId,
                                                                   @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(studentDashboardService.childDashboard(
                schoolId, Long.valueOf(jwt.getSubject()), studentId));
    }
}
