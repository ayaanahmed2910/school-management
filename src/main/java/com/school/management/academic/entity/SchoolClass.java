package com.school.management.academic.entity;

import com.school.management.common.entity.BaseEntity;
import com.school.management.school.entity.School;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLRestriction;

@Getter
@Setter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "school_class")
@SQLRestriction("deleted = false")
public class SchoolClass extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "school_id", nullable = false)
    private School school;

    @Column(name = "name", nullable = false, length = 50)
    private String name;

    @Column(name = "display_order", nullable = false)
    private int displayOrder;

    @Builder
    public SchoolClass(School school, String name, int displayOrder) {
        this.school = school;
        this.name = name;
        this.displayOrder = displayOrder;
    }
}
