package com.school.management.fee.razorpay;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

// One payment, as Razorpay describes it. amount is in paise.
// status: created, authorized, captured, refunded or failed. "captured" = the school has the money.
@JsonIgnoreProperties(ignoreUnknown = true)
public record RazorpayPayment(String id, String status, long amount, String currency,
                              @JsonProperty("order_id") String orderId) {
}
