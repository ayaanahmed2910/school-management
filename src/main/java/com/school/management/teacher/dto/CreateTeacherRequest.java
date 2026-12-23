package com.school.management.teacher.dto;

import jakarta.validation.constraints.*;

import java.time.LocalDate;

public record CreateTeacherRequest(
        @NotBlank @Email @Size(max = 150) String email,
        @NotBlank @Size(min = 8, max = 100) String password,
        @NotBlank @Size(max = 150) String fullName,
        @NotBlank @Size(max = 30) String employeeNo,
        @NotBlank @Pattern(regexp = "^[0-9+\\- ]{7,20}$",
                message = "must be a valid phone number") String phone,
        @NotNull LocalDate joiningDate) {
}
