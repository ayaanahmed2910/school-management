package com.school.management.fee.entity;

import com.school.management.academic.entity.Term;
import com.school.management.common.entity.BaseEntity;
import com.school.management.enrollment.entity.Enrollment;
import com.school.management.school.entity.School;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLRestriction;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "fee_invoice")
@SQLRestriction("deleted = false")
public class FeeInvoice extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "school_id", nullable = false)
    private School school;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "enrollment_id", nullable = false)
    private Enrollment enrollment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "term_id", nullable = false)
    private Term term;

    @Column(name = "fee_type", nullable = false, length = 50)
    private String feeType;

    @Column(name = "amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;

    @Builder
    public FeeInvoice(School school, Enrollment enrollment, Term term,
                      String feeType, BigDecimal amount, LocalDate dueDate) {
        this.school = school;
        this.enrollment = enrollment;
        this.term = term;
        this.feeType = feeType;
        this.amount = amount;
        this.dueDate = dueDate;
    }
}
