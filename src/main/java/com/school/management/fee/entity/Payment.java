package com.school.management.fee.entity;

import com.school.management.common.entity.BaseEntity;
import com.school.management.school.entity.School;
import com.school.management.user.entity.UserAccount;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.SQLRestriction;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Entity
@Immutable                        // Hibernate will never UPDATE this row
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "payment")
@SQLRestriction("deleted = false")
public class Payment extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "school_id", nullable = false)
    private School school;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "fee_invoice_id", nullable = false)
    private FeeInvoice feeInvoice;

    @Column(name = "amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    @Column(name = "paid_on", nullable = false)
    private LocalDate paidOn;

    @Enumerated(EnumType.STRING)
    @Column(name = "method", nullable = false, length = 20)
    private PaymentMethod method;

    @Column(name = "reference", length = 100)
    private String reference;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reversal_of")
    private Payment reversalOf;          // null for a normal payment

    @Column(name = "note", length = 255)
    private String note;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "received_by", nullable = false)
    private UserAccount receivedBy;

    @Builder
    public Payment(School school, FeeInvoice feeInvoice, BigDecimal amount, LocalDate paidOn,
                   PaymentMethod method, String reference, Payment reversalOf, String note,
                   UserAccount receivedBy) {
        this.school = school;
        this.feeInvoice = feeInvoice;
        this.amount = amount;
        this.paidOn = paidOn;
        this.method = method;
        this.reference = reference;
        this.reversalOf = reversalOf;
        this.note = note;
        this.receivedBy = receivedBy;
    }
}
