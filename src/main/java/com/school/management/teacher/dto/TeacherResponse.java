package com.school.management.teacher.dto;

import java.time.LocalDate;

public record TeacherResponse(Long id, Long userId, String fullName, String email,
                              String employeeNo, String phone, LocalDate joiningDate, Long version) {
}
