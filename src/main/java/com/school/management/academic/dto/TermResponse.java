package com.school.management.academic.dto;

import java.time.LocalDate;

public record TermResponse(Long id, String name, LocalDate startDate,
                           LocalDate endDate, Long version) {
}
