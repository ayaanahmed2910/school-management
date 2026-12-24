package com.school.management.exam.entity;

import com.school.management.common.entity.BaseEntity;
import com.school.management.enrollment.entity.Enrollment;
import com.school.management.school.entity.School;
import com.school.management.user.entity.UserAccount;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLRestriction;

// What the principal wrote under one report card
@Getter
@Setter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "report_remark")
@SQLRestriction("deleted = false")
public class ReportRemark extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "school_id", nullable = false)
    private School school;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "exam_id", nullable = false)
    private Exam exam;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "enrollment_id", nullable = false)
    private Enrollment enrollment;

    @Column(name = "remark", nullable = false, length = 500)
    private String remark;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "written_by", nullable = false)
    private UserAccount writtenBy;

    @Builder
    public ReportRemark(School school, Exam exam, Enrollment enrollment, String remark, UserAccount writtenBy) {
        this.school = school;
        this.exam = exam;
        this.enrollment = enrollment;
        this.remark = remark;
        this.writtenBy = writtenBy;
    }
}
