package com.school.management.auth.dto;

public record LoginResponse(String token, long expiresInSeconds, String role) {
}
