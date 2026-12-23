package com.school.management.teacher.entity;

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
@Table(name = "teacher")
@SQLRestriction("deleted = false")
public class Teacher extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "school_id", nullable = false)
    private School school;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private UserAccount user;

    @Column(name = "employee_no", nullable = false, length = 30)
    private String employeeNo;

    @Column(name = "phone", nullable = false, length = 20)
    private String phone;

    @Column(name = "joining_date", nullable = false)
    private LocalDate joiningDate;

    @Builder
    public Teacher(School school, UserAccount user, String employeeNo,
                   String phone, LocalDate joiningDate) {
        this.school = school;
        this.user = user;
        this.employeeNo = employeeNo;
        this.phone = phone;
        this.joiningDate = joiningDate;
    }
}
