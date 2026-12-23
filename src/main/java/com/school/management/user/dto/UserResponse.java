package com.school.management.user.dto;

public record UserResponse(Long id, String email, String fullName,
                           String role, boolean active, Long schoolId) {
}
