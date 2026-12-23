package com.school.management.academic.dto;

import java.math.BigDecimal;

public record GradeScaleResponse(Long id, String grade, BigDecimal minPercent) {
}
