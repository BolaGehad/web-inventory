package com.apex.inventory.auth;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

class JwtTokenServiceTest {
    @Test
    void issuesSignedTokenWithExpectedIssuerSubjectRolesAndExpiration() {
        Instant now = Instant.parse("2026-11-26T12:00:00Z");
        KeyPair keyPair = createKeyPair();
        var jwk = new RSAKey.Builder((RSAPublicKey) keyPair.getPublic())
                .privateKey((RSAPrivateKey) keyPair.getPrivate())
                .algorithm(com.nimbusds.jose.JWSAlgorithm.RS256)
                .keyID(JwtSecurityConfiguration.JWT_KEY_ID)
                .build();
        var encoder = new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(jwk)));
        JwtTokenService service = new JwtTokenService(
                encoder, Clock.fixed(now, ZoneOffset.UTC), "https://apex-inventory.test",
                "apex-inventory-api", Duration.ofMinutes(15));
        UUID userId = UUID.randomUUID();
        InventoryUser user = new InventoryUser(
                userId, "manager@example.test", "{bcrypt}not-used", "Manager", true,
                List.of("INVENTORY_MANAGER"));

        String token = service.issue(user);
        JwtDecoder decoder = NimbusJwtDecoder.withPublicKey((RSAPublicKey) keyPair.getPublic())
                .signatureAlgorithm(SignatureAlgorithm.RS256)
                .build();
        JwtTimestampValidator timestampValidator = new JwtTimestampValidator(Duration.ZERO);
        timestampValidator.setClock(Clock.fixed(now, ZoneOffset.UTC));
        ((NimbusJwtDecoder) decoder).setJwtValidator(timestampValidator);
        var decoded = decoder.decode(token);

        assertEquals("https://apex-inventory.test", decoded.getIssuer().toString());
        assertEquals(userId.toString(), decoded.getSubject());
        assertEquals(List.of("apex-inventory-api"), decoded.getAudience());
        assertEquals("manager@example.test", decoded.getClaimAsString("email"));
        assertEquals(List.of("INVENTORY_MANAGER"), decoded.getClaimAsStringList("roles"));
        assertEquals(now.plus(Duration.ofMinutes(15)), decoded.getExpiresAt());
    }

    @Test
    void rejectsZeroOrNegativeLifetime() {
        JwtEncoder encoder = mock(JwtEncoder.class);
        var clock = Clock.systemUTC();

        assertThrows(IllegalArgumentException.class,
                () -> new JwtTokenService(encoder, clock, "https://apex-inventory.test", "aud", Duration.ZERO));
        assertThrows(IllegalArgumentException.class,
                () -> new JwtTokenService(encoder, clock, "https://apex-inventory.test", "aud", Duration.ofMillis(500)));
        assertThrows(IllegalArgumentException.class,
                () -> new JwtTokenService(encoder, clock, "https://apex-inventory.test", "aud", Duration.ofSeconds(-1)));
    }

    @Test
    void requiresHttpsIssuerAndNonblankAudience() {
        JwtEncoder encoder = mock(JwtEncoder.class);
        Clock clock = Clock.systemUTC();

        assertThrows(IllegalArgumentException.class,
                () -> new JwtTokenService(encoder, clock, "apex-inventory", "aud", Duration.ofMinutes(15)));
        assertThrows(IllegalArgumentException.class,
                () -> new JwtTokenService(encoder, clock, "http://apex-inventory.test", "aud", Duration.ofMinutes(15)));
        assertThrows(IllegalArgumentException.class,
                () -> new JwtTokenService(encoder, clock, "https://apex-inventory.test", " ", Duration.ofMinutes(15)));
    }

    private static KeyPair createKeyPair() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            return generator.generateKeyPair();
        } catch (Exception exception) {
            throw new ExceptionInInitializerError(exception);
        }
    }
}
