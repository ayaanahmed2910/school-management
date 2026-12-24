package com.school.management.user.controller;

import com.school.management.user.dto.CreateUserRequest;
import com.school.management.user.dto.UserResponse;
import com.school.management.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/schools/{schoolId}/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN') and @schoolAccess.canAccess(#schoolId)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<UserResponse> create(@PathVariable Long schoolId,
                                               @Valid @RequestBody CreateUserRequest request,
                                               @AuthenticationPrincipal Jwt token) {   // the caller's token
        boolean isSuperAdmin = "SUPER_ADMIN".equals(token.getClaimAsString("role"));
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.create(schoolId, request, isSuperAdmin));
    }

    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SCHOOL_ADMIN','PRINCIPAL') and @schoolAccess.canAccess(#schoolId)")
    @GetMapping
    public ResponseEntity<List<UserResponse>> list(@PathVariable Long schoolId) {
        return ResponseEntity.ok(userService.list(schoolId));
    }
}
