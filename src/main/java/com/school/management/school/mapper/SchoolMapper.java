package com.school.management.school.mapper;

import com.school.management.school.dto.SchoolResponse;
import com.school.management.school.entity.School;

public class SchoolMapper {
    private SchoolMapper() {
    }

    public static SchoolResponse toResponse(School s) {
        return new SchoolResponse(s.getId(), s.getCode(), s.getName(), s.getVersion());
    }
}
