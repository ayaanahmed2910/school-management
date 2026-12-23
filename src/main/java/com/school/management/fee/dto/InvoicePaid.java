package com.school.management.fee.dto;

import java.math.BigDecimal;

// one result line: invoice 7 has 2000.00 paid in total
public interface InvoicePaid {
    Long getInvoiceId();
    BigDecimal getPaid();
}
