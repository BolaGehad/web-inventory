package com.apex.inventory.auth;

import java.util.UUID;

public record AccessToken(
        String accessToken,
        String tokenType,
        long expiresIn,
        UserProfile user) {

    public record UserProfile(UUID id, String email, String displayName, java.util.List<String> roles) {
    }
}
