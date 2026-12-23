package com.school.management.attendance.entity;

import com.school.management.common.entity.BaseEntity;
import com.school.management.enrollment.entity.Enrollment;
import com.school.management.school.entity.School;
import com.school.management.user.entity.UserAccount;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLRestriction;

import java.time.LocalDate;

@Getter
@Setter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "attendance")
@SQLRestriction("deleted = false")
public class Attendance extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "school_id", nullable = false)
    private School school;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "enrollment_id", nullable = false)
    private Enrollment enrollment;

    @Column(name = "attendance_date", nullable = false)
    private LocalDate attendanceDate;

    @Enumerated(EnumType.STRING)          // saves "PRESENT", not 0
    @Column(name = "status", nullable = false, length = 10)
    private AttendanceStatus status;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "marked_by", nullable = false)
    private UserAccount markedBy;

    @Builder
    public Attendance(School school, Enrollment enrollment, LocalDate attendanceDate,
                      AttendanceStatus status, UserAccount markedBy) {
        this.school = school;
        this.enrollment = enrollment;
        this.attendanceDate = attendanceDate;
        this.status = status;
        this.markedBy = markedBy;
    }
}
