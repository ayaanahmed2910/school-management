package com.school.management.common.exception;

// Razorpay could not be reached, or it refused our request
public class PaymentGatewayException extends RuntimeException {

    public PaymentGatewayException(String message, Throwable cause) {
        super(message, cause);
    }
}
