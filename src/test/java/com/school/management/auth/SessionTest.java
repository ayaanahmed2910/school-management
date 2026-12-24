package com.school.management.auth;

import com.school.management.SchoolTest;
import com.school.management.auth.entity.RefreshToken;
import com.school.management.auth.repository.RefreshTokenRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class SessionTest extends SchoolTest {

    @Autowired RefreshTokenRepository refreshTokenRepository;

    Cookie login(boolean rememberMe) throws Exception {
        MockHttpServletResponse answer = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"sara@test.com\",\"password\":\"%s\",\"rememberMe\":%s}".formatted(PASSWORD, rememberMe)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.token").isNotEmpty()).andReturn().getResponse();
        assertThat(answer.getHeader("Set-Cookie")).contains("HttpOnly", "SameSite=Strict", "Path=/api/auth");
        return answer.getCookie("eduvanta_refresh");
    }

    Cookie refresh(Cookie cookie, int expectedStatus) throws Exception {
        return mockMvc.perform(post("/api/auth/refresh").cookie(cookie)).andExpect(status().is(expectedStatus))
                .andReturn().getResponse().getCookie("eduvanta_refresh");
    }

    @Test
    void cookieGivesANewToken_andANewCookie() throws Exception {
        Cookie first = login(true);
        assertThat(first.getMaxAge()).isEqualTo(7 * 24 * 3600);
        assertThat(login(false).getMaxAge()).isEqualTo(-1);       // gone when the browser is closed
        assertThat(refreshTokenRepository.findAll()).noneMatch(t -> t.getTokenHash().equals(first.getValue()));

        Cookie second = refresh(first, 200);
        assertThat(second.getValue()).isNotEqualTo(first.getValue());
        refresh(second, 200);
    }

    @Test
    void afterLogout_theCookieIsWorthNothing() throws Exception {
        Cookie cookie = login(true);
        mockMvc.perform(post("/api/auth/logout").cookie(cookie)).andExpect(status().isNoContent());
        refresh(cookie, 401);
        mockMvc.perform(post("/api/auth/refresh")).andExpect(status().isUnauthorized());
    }

    @Test
    void aCopiedOldCookie_endsTheWholeLogin() throws Exception {
        Cookie old = login(true);
        Cookie current = refresh(old, 200);
        refresh(old, 200);                                        // seconds later: a second browser tab, fine

        refreshTokenRepository.findAll().stream().filter(t -> t.getUsedAt() != null)
                .forEach(t -> t.setUsedAt(Instant.now().minusSeconds(60)));
        entityManager.flush();
        refresh(old, 401);                                        // a minute later: somebody copied it
        refresh(current, 401);
    }

    @Test
    void aBlockedAccount_canNotStayLoggedIn() throws Exception {
        Cookie cookie = login(true);
        parent.setActive(false);
        entityManager.flush();
        refresh(cookie, 401);
    }
}
