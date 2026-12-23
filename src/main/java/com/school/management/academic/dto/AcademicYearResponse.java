package com.school.management.academic.dto;

import java.time.LocalDate;

public record AcademicYearResponse(Long id, String name, LocalDate startDate,
                                   LocalDate endDate, boolean current, Long version) {
}
