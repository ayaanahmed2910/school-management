package com.school.management.config;

import com.school.management.user.entity.Role;
import com.school.management.user.entity.UserAccount;
import com.school.management.user.repository.UserAccountRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class SuperAdminInitializer implements CommandLineRunner {

    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.super-admin.email}")
    private String email;

    @Value("${app.super-admin.password}")
    private String password;

    @Override
    public void run(String... args) {
        if (userAccountRepository.existsByEmailIgnoreCase(email)) {
            return; // already created on an earlier start
        }
        userAccountRepository.save(UserAccount.builder()
                .school(null)                                // Super Admin has no school
                .email(email)
                .passwordHash(passwordEncoder.encode(password))  // hash it!
                .fullName("Super Admin")
                .role(Role.SUPER_ADMIN)
                .build());
        log.info("Created first Super Admin: {}", email);
    }
}
