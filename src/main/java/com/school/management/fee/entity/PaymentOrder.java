package com.school.management.fee.entity;

import com.school.management.common.entity.BaseEntity;
import com.school.management.school.entity.School;
import com.school.management.user.entity.UserAccount;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.SQLRestriction;

import java.math.BigDecimal;

// One online payment that a student started
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "payment_order")
@SQLRestriction("deleted = false")
public class PaymentOrder extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "school_id", nullable = false)
    private School school;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "fee_invoice_id", nullable = false)
    private FeeInvoice feeInvoice;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "started_by", nullable = false)
    private UserAccount startedBy;

    @Column(name = "amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private PaymentOrderStatus status;

    @Column(name = "razorpay_order_id", nullable = false, length = 50)
    private String razorpayOrderId;

    @Column(name = "razorpay_payment_id", length = 50)
    private String razorpayPaymentId;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "payment_id")
    private Payment payment;

    @Builder
    public PaymentOrder(School school, FeeInvoice feeInvoice, UserAccount startedBy,
                        BigDecimal amount, String razorpayOrderId) {
        this.school = school;
        this.feeInvoice = feeInvoice;
        this.startedBy = startedBy;
        this.amount = amount;
        this.razorpayOrderId = razorpayOrderId;
        this.status = PaymentOrderStatus.CREATED;
    }

    // Razorpay counts in paise: 1250.50 rupees = 125050 paise
    public long amountInPaise() {
        return amount.movePointRight(2).longValueExact();
    }

    public void markPaid(String razorpayPaymentId, Payment payment) {
        this.status = PaymentOrderStatus.PAID;
        this.razorpayPaymentId = razorpayPaymentId;
        this.payment = payment;
    }

    public void markRefundNeeded(String razorpayPaymentId) {
        this.status = PaymentOrderStatus.REFUND_NEEDED;
        this.razorpayPaymentId = razorpayPaymentId;
    }
}
