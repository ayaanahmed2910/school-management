package com.school.management.academic.entity;

import com.school.management.common.entity.BaseEntity;
import com.school.management.school.entity.School;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLRestriction;

import java.time.LocalDate;

@Getter
@Setter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "academic_year")
@SQLRestriction("deleted = false")
public class AcademicYear extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "school_id", nullable = false)
    private School school;

    @Column(name = "name", nullable = false, length = 50)
    private String name;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Column(name = "is_current", nullable = false)
    private boolean current = false;

    @Builder
    public AcademicYear(School school, String name, LocalDate startDate, LocalDate endDate) {
        this.school = school;
        this.name = name;
        this.startDate = startDate;
        this.endDate = endDate;
    }
}
