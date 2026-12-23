package com.school.management.auth.service;

import com.school.management.auth.dto.LoginRequest;
import com.school.management.auth.dto.LoginResponse;

public interface AuthService {

    LoginResponse login(LoginRequest request);
}
