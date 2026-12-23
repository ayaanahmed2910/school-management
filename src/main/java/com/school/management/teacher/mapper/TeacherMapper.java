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
                t.getEmployeeNo(), t.getPhone(), t.getJoiningDate());
    }
}
