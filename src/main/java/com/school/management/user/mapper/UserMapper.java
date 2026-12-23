package com.school.management.user.mapper;

import com.school.management.user.dto.UserResponse;
import com.school.management.user.entity.UserAccount;

public class UserMapper {
    private UserMapper() {
    }

    public static UserResponse toResponse(UserAccount u) {
        return new UserResponse(u.getId(), u.getEmail(), u.getFullName(), u.getRole().name(),
                u.isActive(), u.getSchool() == null ? null : u.getSchool().getId());
    }
}
