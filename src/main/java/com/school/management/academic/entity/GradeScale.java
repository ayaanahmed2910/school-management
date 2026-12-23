package com.school.management.academic.entity;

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
@Table(name = "grade_scale")
@SQLRestriction("deleted = false")
public class GradeScale extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "school_id", nullable = false)
    private School school;

    @Column(name = "grade", nullable = false, length = 5)
    private String grade;

    @Column(name = "min_percent", nullable = false, precision = 5, scale = 2)
    private BigDecimal minPercent;   // BigDecimal = exact decimal number in Java

    @Builder
    public GradeScale(School school, String grade, BigDecimal minPercent) {
        this.school = school;
        this.grade = grade;
        this.minPercent = minPercent;
    }
}
