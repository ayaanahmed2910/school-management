package com.school.management.parent.mapper;

import com.school.management.parent.dto.ChildResponse;
import com.school.management.parent.dto.ParentResponse;
import com.school.management.parent.entity.ParentStudent;

public class ParentMapper {
    private ParentMapper() {
    }

    public static ParentResponse toParent(ParentStudent link) {
        return new ParentResponse(link.getParent().getId(), link.getParent().getFullName(),
                link.getParent().getEmail(), link.getRelation().name());
    }

    public static ChildResponse toChild(ParentStudent link) {
        return new ChildResponse(link.getStudent().getId(), link.getStudent().getUser().getFullName(),
                link.getStudent().getAdmissionNo(), link.getRelation().name());
    }
}
