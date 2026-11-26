package com.apex.inventory.auth;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InventoryAuthenticationServiceTest {
    private InventoryUserRepository repository;
    private PasswordEncoder passwordEncoder;
    private JwtTokenService tokenService;
    private InventoryAuthenticationService service;

    @BeforeEach
    void setUp() {
        repository = mock(InventoryUserRepository.class);
        passwordEncoder = PasswordEncoderFactories.createDelegatingPasswordEncoder();
        tokenService = mock(JwtTokenService.class);
        when(tokenService.accessTokenTtl()).thenReturn(Duration.ofMinutes(15));
        service = new InventoryAuthenticationService(repository, passwordEncoder, tokenService);
    }

    @Test
    void logsInEnabledAccountWithCaseInsensitiveEmailAndReturnsSafeProfile() {
        UUID id = UUID.randomUUID();
        String hash = passwordEncoder.encode("correct horse battery staple");
        InventoryUser account = new InventoryUser(
                id, "manager@example.test", hash, "A Manager", true, List.of("INVENTORY_MANAGER"));
        when(repository.findByEmail("manager@example.test")).thenReturn(Optional.of(account));
        when(tokenService.issue(account)).thenReturn("signed.jwt.value");

        AccessToken result = service.login(" Manager@Example.Test ", "correct horse battery staple");

        assertEquals("signed.jwt.value", result.accessToken());
        assertEquals("Bearer", result.tokenType());
        assertEquals(900, result.expiresIn());
        assertEquals(id, result.user().id());
        assertEquals(List.of("INVENTORY_MANAGER"), result.user().roles());
        verify(repository).findByEmail("manager@example.test");
        verify(tokenService).issue(account);
    }

    @Test
    void usesSameCredentialErrorForMissingUserAndWrongPassword() {
        when(repository.findByEmail("missing@example.test")).thenReturn(Optional.empty());
        when(repository.findByEmail("staff@example.test")).thenReturn(Optional.of(new InventoryUser(
                UUID.randomUUID(), "staff@example.test", passwordEncoder.encode("real-password"),
                "A Staff Member", true, List.of("INVENTORY_STAFF"))));

        assertThrows(BadCredentialsException.class,
                () -> service.login("missing@example.test", "wrong-password"));
        assertThrows(BadCredentialsException.class,
                () -> service.login("staff@example.test", "wrong-password"));
        verify(tokenService, never()).issue(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void rejectsDisabledAccountEvenWhenPasswordMatches() {
        String hash = passwordEncoder.encode("correct-password");
        InventoryUser disabled = new InventoryUser(
                UUID.randomUUID(), "disabled@example.test", hash, "Disabled", false, List.of());
        when(repository.findByEmail(anyString())).thenReturn(Optional.of(disabled));

        assertThrows(BadCredentialsException.class,
                () -> service.login("disabled@example.test", "correct-password"));
        verify(tokenService, never()).issue(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void rejectsMissingCredentials() {
        assertThrows(BadCredentialsException.class, () -> service.login(" ", "password"));
        assertThrows(BadCredentialsException.class, () -> service.login("staff@example.test", ""));
    }
}
