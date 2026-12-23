package com.school.management.user.dto;

import com.school.management.user.entity.Role;
import jakarta.validation.constraints.*;

public record CreateUserRequest(
        @NotBlank @Email @Size(max = 150) String email,
        @NotBlank @Size(max = 150) String fullName,
        @NotBlank @Size(min = 8, max = 100) String password,   // first password, set by admin
        @NotNull Role role) {
}
