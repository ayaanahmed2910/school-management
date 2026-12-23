package com.school.management.student.dto;

import java.time.LocalDate;

public record StudentResponse(Long id, Long userId, String fullName, String email,
                              String admissionNo, LocalDate dateOfBirth, String gender,
                              String guardianName, String guardianPhone, Long version) {
}
