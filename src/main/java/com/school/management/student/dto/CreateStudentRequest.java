package com.school.management.student.dto;

import com.school.management.student.entity.Gender;
import jakarta.validation.constraints.*;

import java.time.LocalDate;

public record CreateStudentRequest(
        // login part
        @NotBlank @Email @Size(max = 150) String email,
        @NotBlank @Size(min = 8, max = 100) String password,
        @NotBlank @Size(max = 150) String fullName,
        // school part
        @NotBlank @Size(max = 30) String admissionNo,
        @NotNull @Past LocalDate dateOfBirth,                       // must be in the past
        @NotNull Gender gender,
        @NotBlank @Size(max = 150) String guardianName,
        @NotBlank @Pattern(regexp = "^[0-9+\\- ]{7,20}$",
                message = "must be a valid phone number") String guardianPhone) {
}
