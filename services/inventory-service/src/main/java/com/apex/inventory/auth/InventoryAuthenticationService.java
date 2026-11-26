package com.apex.inventory.auth;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
public class InventoryAuthenticationService {
    private static final String DUMMY_BCRYPT_HASH =
            "{bcrypt}$2a$10$dXJ3SW6G7P50lGmMkkmwe.20cQQubK3.HZWzG3YB1tlRy.fqvM/BG";

    private final InventoryUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService tokenService;

    public InventoryAuthenticationService(
            InventoryUserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenService tokenService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
    }

    public AccessToken login(String email, String password) {
        if (email == null || email.isBlank() || password == null || password.isEmpty()) {
            throw new BadCredentialsException("Invalid credentials");
        }

        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        Optional<InventoryUser> user = userRepository.findByEmail(normalizedEmail);
        if (user.isEmpty()) {
            passwordEncoder.matches(password, DUMMY_BCRYPT_HASH);
            throw new BadCredentialsException("Invalid credentials");
        }

        InventoryUser account = user.get();
        if (!passwordEncoder.matches(password, account.passwordHash()) || !account.enabled()) {
            throw new BadCredentialsException("Invalid credentials");
        }

        String jwt = tokenService.issue(account);
        return new AccessToken(
                jwt,
                "Bearer",
                tokenService.accessTokenTtl().toSeconds(),
                new AccessToken.UserProfile(account.id(), account.email(), account.displayName(), account.roles()));
    }

    public AccessToken.UserProfile profile(UUID userId) {
        InventoryUser account = requireEnabledUser(userId);
        return new AccessToken.UserProfile(account.id(), account.email(), account.displayName(), account.roles());
    }

    public AccessToken.UserProfile updateProfile(UUID userId, String displayName) {
        requireEnabledUser(userId);
        if (displayName == null || displayName.isBlank() || displayName.trim().length() > 120) {
            throw new IllegalArgumentException("Display name is required and must be at most 120 characters");
        }
        String trimmed = displayName.trim();
        userRepository.updateDisplayName(userId, trimmed);
        InventoryUser updated = requireEnabledUser(userId);
        return new AccessToken.UserProfile(updated.id(), updated.email(), updated.displayName(), updated.roles());
    }

    public void changePassword(UUID userId, String currentPassword, String newPassword) {
        InventoryUser account = requireEnabledUser(userId);
        if (currentPassword == null || currentPassword.isEmpty()
                || !passwordEncoder.matches(currentPassword, account.passwordHash())) {
            throw new BadCredentialsException("Current password is incorrect");
        }
        if (newPassword == null || newPassword.length() < 12 || newPassword.length() > 72) {
            throw new IllegalArgumentException("New password must be between 12 and 72 characters");
        }
        if (newPassword.equals(currentPassword)) {
            throw new IllegalArgumentException("New password must be different from your current password");
        }
        userRepository.updatePasswordHash(userId, passwordEncoder.encode(newPassword));
    }

    private InventoryUser requireEnabledUser(UUID userId) {
        InventoryUser account = userRepository.findById(userId)
                .orElseThrow(() -> new BadCredentialsException("User not found"));
        if (!account.enabled()) {
            throw new BadCredentialsException("Account is disabled");
        }
        return account;
    }
}
