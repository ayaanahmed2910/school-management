package com.school.management.teacher.mapper;

import com.school.management.teacher.dto.TeacherResponse;
import com.school.management.teacher.entity.Teacher;
import com.school.management.user.entity.UserAccount;

public class TeacherMapper {
    private TeacherMapper() {
    }

    public static TeacherResponse toResponse(Teacher t) {
        UserAccount u = t.getUser();
        return new TeacherResponse(t.getId(), u.getId(), u.getFullName(), u.getEmail(),
                t.getEmployeeNo(), t.getPhone(), t.getJoiningDate(),
                version(t));
    }

    // One form changes two tables: the profile and the login account (name, email).
    // Both versions only go up, so the sum changes when either of them changes.
    public static Long version(Teacher t) {
        return t.getVersion() + t.getUser().getVersion();
    }
}
