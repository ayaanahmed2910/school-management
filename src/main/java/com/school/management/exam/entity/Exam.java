package com.school.management.exam.entity;

import com.school.management.academic.entity.AcademicYear;
import com.school.management.academic.entity.SchoolClass;
import com.school.management.academic.entity.Subject;
import com.school.management.common.entity.BaseEntity;
import com.school.management.school.entity.School;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLRestriction;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "exam")
@SQLRestriction("deleted = false")
public class Exam extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "school_id", nullable = false)
    private School school;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "school_class_id", nullable = false)
    private SchoolClass schoolClass;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "academic_year_id", nullable = false)
    private AcademicYear academicYear;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    // null = students and parents can not see the results yet
    @Column(name = "published_at")
    private Instant publishedAt;

    // the children: saving the exam also saves these (cascade)
    @OneToMany(mappedBy = "exam", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ExamSubject> subjects = new ArrayList<>();

    @Builder
    public Exam(School school, SchoolClass schoolClass, AcademicYear academicYear, String name, LocalDate startDate) {
        this.school = school;
        this.schoolClass = schoolClass;
        this.academicYear = academicYear;
        this.name = name;
        this.startDate = startDate;
    }

    // always add children through the parent, so both sides stay linked
    public void addSubject(Subject subject, BigDecimal maxMarks, BigDecimal passMarks) {
        subjects.add(ExamSubject.builder().school(school).exam(this)
                .subject(subject).maxMarks(maxMarks).passMarks(passMarks).build());
    }
}
