package com.school.management.student.mapper;

import com.school.management.student.dto.StudentResponse;
import com.school.management.student.entity.Student;
import com.school.management.user.entity.UserAccount;

public class StudentMapper {
    private StudentMapper() {
    }

    public static StudentResponse toResponse(Student s) {
        UserAccount u = s.getUser();
        return new StudentResponse(s.getId(), u.getId(), u.getFullName(), u.getEmail(),
                s.getAdmissionNo(), s.getDateOfBirth(), s.getGender().name(),
                s.getGuardianName(), s.getGuardianPhone(),
                version(s));
    }

    // One form changes two tables: the profile and the login account (name, email).
    // Both versions only go up, so the sum changes when either of them changes.
    public static Long version(Student s) {
        return s.getVersion() + s.getUser().getVersion();
    }
}
