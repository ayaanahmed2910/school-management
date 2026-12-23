package com.school.management.school.entity;

import com.school.management.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLRestriction;

@Getter
@Setter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "school")
@SQLRestriction("deleted = false")
public class School extends BaseEntity {

    @Column(name = "code", nullable = false, unique = true, length = 30)
    private String code;

    @Column(name = "name", nullable = false, length = 200)
    private String name;

    @Builder
    public School(String code, String name) {
        this.code = code;
        this.name = name;
    }
}
