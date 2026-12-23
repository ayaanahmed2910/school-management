package com.school.management.fee.entity;

import com.school.management.academic.entity.AcademicYear;
import com.school.management.academic.entity.SchoolClass;
import com.school.management.common.entity.BaseEntity;
import com.school.management.school.entity.School;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLRestriction;

import java.math.BigDecimal;

@Getter
@Setter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "fee_structure")
@SQLRestriction("deleted = false")
public class FeeStructure extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "school_id", nullable = false)
    private School school;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "school_class_id", nullable = false)
    private SchoolClass schoolClass;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "academic_year_id", nullable = false)
    private AcademicYear academicYear;

    @Column(name = "fee_type", nullable = false, length = 50)
    private String feeType;

    @Column(name = "amount_per_term", nullable = false, precision = 10, scale = 2)
    private BigDecimal amountPerTerm;

    @Builder
    public FeeStructure(School school, SchoolClass schoolClass, AcademicYear academicYear,
                        String feeType, BigDecimal amountPerTerm) {
        this.school = school;
        this.schoolClass = schoolClass;
        this.academicYear = academicYear;
        this.feeType = feeType;
        this.amountPerTerm = amountPerTerm;
    }
}
