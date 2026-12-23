package com.school.management.academic.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SchoolClassRequest(@NotBlank @Size(max = 50) String name,
                                 @NotNull @Min(0) Integer displayOrder) {
}
