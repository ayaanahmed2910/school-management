package com.school.management.fee.mapper;

import com.school.management.enrollment.entity.Enrollment;
import com.school.management.fee.dto.FeeInvoiceResponse;
import com.school.management.fee.entity.FeeInvoice;

import java.math.BigDecimal;
import java.time.LocalDate;

public class FeeInvoiceMapper {
    private FeeInvoiceMapper() {
    }

    public static FeeInvoiceResponse toResponse(FeeInvoice i, BigDecimal paid) {
        Enrollment e = i.getEnrollment();
        BigDecimal balance = i.getAmount().subtract(paid);
        String status = balance.signum() == 0 ? "PAID" : (paid.signum() > 0 ? "PARTIAL" : "UNPAID");
        boolean overdue = balance.signum() > 0 && i.getDueDate().isBefore(LocalDate.now());

        return new FeeInvoiceResponse(i.getId(), e.getId(), e.getStudent().getUser().getFullName(), e.getRollNo(),
                i.getTerm().getId(), i.getTerm().getName(), i.getFeeType(),
                i.getAmount(), paid, balance, status, i.getDueDate(), overdue);
    }
}
