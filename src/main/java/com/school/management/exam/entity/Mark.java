package com.school.management.exam.entity;

import com.school.management.common.entity.BaseEntity;
import com.school.management.enrollment.entity.Enrollment;
import com.school.management.school.entity.School;
import com.school.management.user.entity.UserAccount;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLRestriction;

import java.math.BigDecimal;

@Getter
@Setter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "mark")
@SQLRestriction("deleted = false")
public class Mark extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "school_id", nullable = false)
    private School school;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "exam_subject_id", nullable = false)
    private ExamSubject examSubject;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "enrollment_id", nullable = false)
    private Enrollment enrollment;

    @Column(name = "marks_obtained", precision = 5, scale = 2)
    private BigDecimal marksObtained;          // null when absent

    @Column(name = "absent", nullable = false)
    private boolean absent;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "entered_by", nullable = false)
    private UserAccount enteredBy;

    @Builder
    public Mark(School school, ExamSubject examSubject, Enrollment enrollment,
                BigDecimal marksObtained, boolean absent, UserAccount enteredBy) {
        this.school = school;
        this.examSubject = examSubject;
        this.enrollment = enrollment;
        this.marksObtained = marksObtained;
        this.absent = absent;
        this.enteredBy = enteredBy;
    }
}
