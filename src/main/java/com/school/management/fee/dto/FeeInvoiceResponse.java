package com.school.management.fee.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

// status: UNPAID, PARTIAL or PAID (calculated, never stored)
public record FeeInvoiceResponse(Long id, Long enrollmentId, String studentName, int rollNo,
                                 Long termId, String termName, String feeType,
                                 BigDecimal amount, BigDecimal paid, BigDecimal balance,
                                 String status, LocalDate dueDate, boolean overdue) {
}
