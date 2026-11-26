package com.apex.inventory.auth;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.Optional;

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
}
