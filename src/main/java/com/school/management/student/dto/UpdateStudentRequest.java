package com.school.management.student.dto;

import com.school.management.student.entity.Gender;
import jakarta.validation.constraints.*;

import java.time.LocalDate;

// Same rules as CreateStudentRequest, but no password: that is a separate thing
public record UpdateStudentRequest(
        @NotBlank @Email @Size(max = 150) String email,
        @NotBlank @Size(max = 150) String fullName,
        @NotBlank @Size(max = 30) String admissionNo,
        @NotNull @Past LocalDate dateOfBirth,
        @NotNull Gender gender,
        @NotBlank @Size(max = 150) String guardianName,
        @NotBlank @Pattern(regexp = "^[0-9+\\- ]{7,20}$",
                message = "must be a valid phone number") String guardianPhone,
        @NotNull Long version) {
}
