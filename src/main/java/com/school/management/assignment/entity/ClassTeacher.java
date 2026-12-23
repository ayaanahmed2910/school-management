package com.school.management.assignment.entity;

import com.school.management.academic.entity.AcademicYear;
import com.school.management.academic.entity.SchoolClass;
import com.school.management.common.entity.BaseEntity;
import com.school.management.school.entity.School;
import com.school.management.teacher.entity.Teacher;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLRestriction;

@Getter
@Setter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "class_teacher")
@SQLRestriction("deleted = false")
public class ClassTeacher extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "school_id", nullable = false)
    private School school;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "school_class_id", nullable = false)
    private SchoolClass schoolClass;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "academic_year_id", nullable = false)
    private AcademicYear academicYear;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "teacher_id", nullable = false)
    private Teacher teacher;

    @Builder
    public ClassTeacher(School school, SchoolClass schoolClass, AcademicYear academicYear, Teacher teacher) {
        this.school = school;
        this.schoolClass = schoolClass;
        this.academicYear = academicYear;
        this.teacher = teacher;
    }
}
