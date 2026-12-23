package com.school.management.academic.mapper;

import com.school.management.academic.dto.TermResponse;
import com.school.management.academic.entity.Term;

public class TermMapper {
    private TermMapper() {
    }

    public static TermResponse toResponse(Term t) {
        return new TermResponse(t.getId(), t.getName(), t.getStartDate(), t.getEndDate(), t.getVersion());
    }
}
