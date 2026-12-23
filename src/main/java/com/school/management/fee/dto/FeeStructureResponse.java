package com.school.management.fee.dto;

import java.math.BigDecimal;

public record FeeStructureResponse(Long id, Long schoolClassId, String className,
                                   Long academicYearId, String academicYearName,
                                   String feeType, BigDecimal amountPerTerm) {
}
