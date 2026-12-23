package com.school.management.school.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SchoolUpdateRequest(@NotBlank @Size(max = 30) String code,
                                  @NotBlank @Size(max = 200) String name,
                                  @NotNull Long version) {
}
