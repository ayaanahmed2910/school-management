package com.school.management.user.service;

import com.school.management.user.dto.CreateUserRequest;
import com.school.management.user.dto.UserResponse;

import java.util.List;

public interface UserService {

    UserResponse create(Long schoolId, CreateUserRequest request, boolean callerIsSuperAdmin);

    List<UserResponse> list(Long schoolId);
}
