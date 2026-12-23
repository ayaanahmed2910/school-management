package com.school.management.academic.mapper;

import com.school.management.academic.dto.SubjectResponse;
import com.school.management.academic.entity.Subject;

public class SubjectMapper {
    private SubjectMapper() {
    }

    public static SubjectResponse toResponse(Subject s) {
        return new SubjectResponse(s.getId(), s.getCode(), s.getName(), s.getVersion());
    }
}
