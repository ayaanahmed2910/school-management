package com.school.management.academic.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SubjectRequest(@NotBlank @Size(max = 30) String code,
                             @NotBlank @Size(max = 150) String name) {
}
