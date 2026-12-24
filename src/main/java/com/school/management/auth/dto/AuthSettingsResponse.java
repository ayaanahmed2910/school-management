package com.school.management.auth.dto;

// What the login page needs to know. The client id is not a secret. Empty = no Google button.
public record AuthSettingsResponse(String googleClientId) {
}
