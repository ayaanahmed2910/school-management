package com.school.management.student.entity;

import com.school.management.common.entity.BaseEntity;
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
@Table(name = "student")
@SQLRestriction("deleted = false")
public class Student extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "school_id", nullable = false)
    private School school;

    @OneToOne(fetch = FetchType.LAZY, optional = false)     // the 1:1 link
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private UserAccount user;

    @Column(name = "admission_no", nullable = false, length = 30)
    private String admissionNo;

    @Column(name = "date_of_birth", nullable = false)
    private LocalDate dateOfBirth;

    @Enumerated(EnumType.STRING)
    @Column(name = "gender", nullable = false, length = 10)
    private Gender gender;

    @Column(name = "guardian_name", nullable = false, length = 150)
    private String guardianName;

    @Column(name = "guardian_phone", nullable = false, length = 20)
    private String guardianPhone;

    @Builder
    public Student(School school, UserAccount user, String admissionNo, LocalDate dateOfBirth,
                   Gender gender, String guardianName, String guardianPhone) {
        this.school = school;
        this.user = user;
        this.admissionNo = admissionNo;
        this.dateOfBirth = dateOfBirth;
        this.gender = gender;
        this.guardianName = guardianName;
        this.guardianPhone = guardianPhone;
    }
}
