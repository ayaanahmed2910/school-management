package com.school.management.teacher.dto;

import jakarta.validation.constraints.*;

import java.time.LocalDate;

// Same rules as CreateTeacherRequest, but no password: that is a separate thing
public record UpdateTeacherRequest(
        @NotBlank @Email @Size(max = 150) String email,
        @NotBlank @Size(max = 150) String fullName,
        @NotBlank @Size(max = 30) String employeeNo,
        @NotBlank @Pattern(regexp = "^[0-9+\\- ]{7,20}$",
                message = "must be a valid phone number") String phone,
        @NotNull LocalDate joiningDate,
        @NotNull Long version) {
}
