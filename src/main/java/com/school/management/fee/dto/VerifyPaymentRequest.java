package com.school.management.fee.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// what the Razorpay window gives to React after a payment
public record VerifyPaymentRequest(@NotBlank @Size(max = 50) String razorpayPaymentId,
                                   @NotBlank @Size(max = 200) String razorpaySignature) {
}
