package com.school.management.auth.dto;

import jakarta.validation.constraints.NotBlank;

// credential = the token from Google's button
public record GoogleLoginRequest(@NotBlank String credential, Boolean rememberMe) {
}
