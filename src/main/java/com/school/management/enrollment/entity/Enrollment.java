package com.school.management.enrollment.entity;

import com.school.management.academic.entity.AcademicYear;
import com.school.management.academic.entity.SchoolClass;
import com.school.management.common.entity.BaseEntity;
import com.school.management.school.entity.School;
import com.school.management.student.entity.Student;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLRestriction;

@Getter
@Setter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "enrollment")
@SQLRestriction("deleted = false")
public class Enrollment extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "school_id", nullable = false)
    private School school;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "school_class_id", nullable = false)
    private SchoolClass schoolClass;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "academic_year_id", nullable = false)
    private AcademicYear academicYear;

    @Column(name = "roll_no", nullable = false)
    private int rollNo;

    @Builder
    public Enrollment(School school, Student student, SchoolClass schoolClass,
                      AcademicYear academicYear, int rollNo) {
        this.school = school;
        this.student = student;
        this.schoolClass = schoolClass;
        this.academicYear = academicYear;
        this.rollNo = rollNo;
    }
}
