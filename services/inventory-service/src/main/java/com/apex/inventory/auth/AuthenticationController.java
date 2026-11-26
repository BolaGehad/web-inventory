package com.apex.inventory.auth;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthenticationController {
    private final InventoryAuthenticationService authenticationService;

    public AuthenticationController(InventoryAuthenticationService authenticationService) {
        this.authenticationService = authenticationService;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody(required = false) LoginRequest request) {
        if (request == null || request.email() == null || request.email().isBlank()
                || request.password() == null || request.password().isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        try {
            return ResponseEntity.ok(authenticationService.login(request.email(), request.password()));
        } catch (BadCredentialsException exception) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
    }

    @GetMapping("/me")
    public ResponseEntity<?> me(@AuthenticationPrincipal Jwt principal) {
        return ResponseEntity.ok(authenticationService.profile(UUID.fromString(principal.getSubject())));
    }

    @PatchMapping("/me")
    public ResponseEntity<?> updateMe(
            @AuthenticationPrincipal Jwt principal,
            @RequestBody(required = false) UpdateProfileRequest request) {
        if (request == null) {
            return ResponseEntity.badRequest().body(Map.of("detail", "Display name is required"));
        }
        try {
            return ResponseEntity.ok(
                    authenticationService.updateProfile(UUID.fromString(principal.getSubject()), request.displayName()));
        } catch (IllegalArgumentException exception) {
            return ResponseEntity.badRequest().body(Map.of("detail", exception.getMessage()));
        }
    }

    @PostMapping("/change-password")
    public ResponseEntity<?> changePassword(
            @AuthenticationPrincipal Jwt principal,
            @RequestBody(required = false) ChangePasswordRequest request) {
        if (request == null) {
            return ResponseEntity.badRequest().body(Map.of("detail", "Password change request is required"));
        }
        try {
            authenticationService.changePassword(
                    UUID.fromString(principal.getSubject()),
                    request.currentPassword(),
                    request.newPassword());
            return ResponseEntity.noContent().build();
        } catch (BadCredentialsException exception) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("detail", exception.getMessage()));
        } catch (IllegalArgumentException exception) {
            return ResponseEntity.badRequest().body(Map.of("detail", exception.getMessage()));
        }
    }

    public record LoginRequest(String email, String password) {
    }

    public record UpdateProfileRequest(String displayName) {
    }

    public record ChangePasswordRequest(String currentPassword, String newPassword) {
    }
}
