package com.school.management.auth.service;

import com.school.management.auth.dto.GoogleLoginRequest;
import com.school.management.auth.dto.LoginRequest;
import com.school.management.auth.dto.LoginResponse;

public interface AuthService {

    // body = the answer for React. refreshSecret = for the cookie, JavaScript can't read it.
    record Session(LoginResponse body, String refreshSecret, boolean remember) {
    }

    Session login(LoginRequest request);

    Session loginWithGoogle(GoogleLoginRequest request);

    Session refresh(String refreshSecret);

    void logout(String refreshSecret);
}
