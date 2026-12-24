package com.school.management.parent.entity;

import com.school.management.common.entity.BaseEntity;
import com.school.management.school.entity.School;
import com.school.management.student.entity.Student;
import com.school.management.user.entity.UserAccount;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;

// One link between a parent account and a child
@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "parent_student")
@SQLDelete(sql = "UPDATE parent_student SET deleted = true, updated_at = now() WHERE id = ? AND version = ?")
@SQLRestriction("deleted = false")
public class ParentStudent extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "school_id", nullable = false)
    private School school;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "parent_user_id", nullable = false)
    private UserAccount parent;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @Enumerated(EnumType.STRING)
    @Column(name = "relation", nullable = false, length = 20)
    private Relation relation;

    @Builder
    public ParentStudent(School school, UserAccount parent, Student student, Relation relation) {
        this.school = school;
        this.parent = parent;
        this.student = student;
        this.relation = relation;
    }
}
