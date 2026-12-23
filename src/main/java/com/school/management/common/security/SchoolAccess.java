package com.school.management.common.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

@Component("schoolAccess")   // the name we use inside @PreAuthorize
public class SchoolAccess {

    public boolean canAccess(Long schoolId) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (!(auth instanceof JwtAuthenticationToken jwtAuth)) {
            return false;                       // no token: no entry
        }
        Jwt token = jwtAuth.getToken();

        if ("SUPER_ADMIN".equals(token.getClaimAsString("role"))) {
            return true;                        // owner can see all schools
        }
        Object tokenSchoolId = token.getClaim("schoolId");
        return tokenSchoolId != null && schoolId != null
                && schoolId == ((Number) tokenSchoolId).longValue();
    }
}
