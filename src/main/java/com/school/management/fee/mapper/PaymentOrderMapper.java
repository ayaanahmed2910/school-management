package com.school.management.fee.mapper;

import com.school.management.fee.dto.PaymentOrderResponse;
import com.school.management.fee.entity.PaymentOrder;
import com.school.management.fee.razorpay.RazorpayClient;

public class PaymentOrderMapper {

    private PaymentOrderMapper() {
    }

    public static PaymentOrderResponse toResponse(PaymentOrder o, String keyId) {
        return new PaymentOrderResponse(o.getId(), o.getFeeInvoice().getId(), o.getAmount(), o.amountInPaise(),
                RazorpayClient.CURRENCY, o.getStatus(), o.getRazorpayOrderId(), o.getRazorpayPaymentId(), keyId);
    }
}
