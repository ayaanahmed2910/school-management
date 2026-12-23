package com.school.management.academic.mapper;

import com.school.management.academic.dto.SchoolClassResponse;
import com.school.management.academic.entity.SchoolClass;

public class SchoolClassMapper {
    private SchoolClassMapper() {
    }

    public static SchoolClassResponse toResponse(SchoolClass c) {
        return new SchoolClassResponse(c.getId(), c.getName(), c.getDisplayOrder(), c.getVersion());
    }
}
