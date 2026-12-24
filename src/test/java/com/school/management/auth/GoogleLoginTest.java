package com.school.management.auth;

import com.school.management.SchoolTest;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.ResultActions;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.time.Instant;
import java.util.Date;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// A small server on this computer plays Google: it gives the public key, and we sign the tokens ourselves
class GoogleLoginTest extends SchoolTest {

    static final RSAKey GOOGLE_KEY = newKey();
    static final HttpServer GOOGLE = startGoogle();

    static RSAKey newKey() {
        try {
            return new RSAKeyGenerator(2048).keyID("google-1").generate();
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    static HttpServer startGoogle() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
            byte[] keys = new JWKSet(GOOGLE_KEY.toPublicJWK()).toString().getBytes();
            server.createContext("/certs", exchange -> {
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, keys.length);
                exchange.getResponseBody().write(keys);
                exchange.close();
            });
            server.start();
            return server;
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    @DynamicPropertySource
    static void settings(DynamicPropertyRegistry registry) {
        registry.add("app.google.client-id", () -> "our-app");
        registry.add("app.google.keys-url", () -> "http://localhost:" + GOOGLE.getAddress().getPort() + "/certs");
    }

    @AfterAll
    static void stopGoogle() {
        GOOGLE.stop(0);
    }

    ResultActions loginWith(RSAKey key, String email, String app, String issuer, boolean verified, int seconds) throws Exception {
        SignedJWT token = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("google-1").build(),
                new JWTClaimsSet.Builder().subject("1").issuer(issuer).audience(app).claim("email", email)
                        .claim("email_verified", verified).issueTime(new Date())
                        .expirationTime(Date.from(Instant.now().plusSeconds(seconds))).build());
        token.sign(new RSASSASigner(key));
        return mockMvc.perform(post("/api/auth/google").contentType(MediaType.APPLICATION_JSON)
                .content("{\"credential\":\"%s\"}".formatted(token.serialize())));
    }

    @Test
    void aKnownEmail_isLoggedIn() throws Exception {
        mockMvc.perform(get("/api/auth/settings")).andExpect(jsonPath("$.googleClientId").value("our-app"));
        loginWith(GOOGLE_KEY, "Sara@test.com", "our-app", "https://accounts.google.com", true, 600)
                .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("PARENT"))
                .andExpect(cookie().exists("eduvanta_refresh"));
    }

    @Test
    void everythingElse_isRefused() throws Exception {
        String google = "https://accounts.google.com";
        loginWith(GOOGLE_KEY, "stranger@test.com", "our-app", google, true, 600).andExpect(status().isUnauthorized());
        loginWith(GOOGLE_KEY, "sara@test.com", "another-app", google, true, 600).andExpect(status().isUnauthorized());
        loginWith(GOOGLE_KEY, "sara@test.com", "our-app", "https://evil.example", true, 600).andExpect(status().isUnauthorized());
        loginWith(GOOGLE_KEY, "sara@test.com", "our-app", google, false, 600).andExpect(status().isUnauthorized());
        loginWith(GOOGLE_KEY, "sara@test.com", "our-app", google, true, -600).andExpect(status().isUnauthorized());
        loginWith(newKey(), "sara@test.com", "our-app", google, true, 600).andExpect(status().isUnauthorized());   // not signed by Google
    }
}
