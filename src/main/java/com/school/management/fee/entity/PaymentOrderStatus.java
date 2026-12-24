package com.school.management.fee.entity;

public enum PaymentOrderStatus {
    CREATED,          // started, the money has not arrived (yet)
    PAID,             // the money arrived and the bill was reduced
    REFUND_NEEDED     // the money arrived, but the bill was already paid in another way
}
