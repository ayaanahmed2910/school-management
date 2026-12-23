package com.school.management.assignment.mapper;

import com.school.management.assignment.dto.ClassTeacherResponse;
import com.school.management.assignment.entity.ClassTeacher;

public class ClassTeacherMapper {
    private ClassTeacherMapper() {
    }

    public static ClassTeacherResponse toResponse(ClassTeacher c) {
        return new ClassTeacherResponse(c.getId(),
                c.getTeacher().getId(), c.getTeacher().getUser().getFullName(),
                c.getSchoolClass().getId(), c.getSchoolClass().getName(),
                c.getAcademicYear().getId(), c.getAcademicYear().getName());
    }
}
