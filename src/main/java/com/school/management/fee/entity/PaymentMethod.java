package com.school.management.fee.entity;

public enum PaymentMethod {
    CASH, UPI, CARD, BANK_TRANSFER, CHEQUE,
    RAZORPAY      // paid online; saved by OnlinePaymentService only
}
