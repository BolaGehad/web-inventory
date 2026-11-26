package com.apex.inventory.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.net.URI;

@Service
public class JwtTokenService {
    private final JwtEncoder jwtEncoder;
    private final Clock clock;
    private final String issuer;
    private final String audience;
    private final Duration accessTokenTtl;

    public JwtTokenService(
            JwtEncoder jwtEncoder,
            Clock clock,
            @Value("${apex.jwt.issuer}") String issuer,
            @Value("${apex.jwt.audience}") String audience,
            @Value("${apex.jwt.access-token-ttl}") Duration accessTokenTtl) {
        URI issuerUri;
        try {
            issuerUri = URI.create(issuer);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("JWT issuer must be an absolute HTTPS URL", exception);
        }
        if (!issuerUri.isAbsolute() || !"https".equalsIgnoreCase(issuerUri.getScheme())
                || issuerUri.getHost() == null || issuerUri.getRawQuery() != null || issuerUri.getRawFragment() != null) {
            throw new IllegalArgumentException("JWT issuer must be an absolute HTTPS URL without query or fragment");
        }
        if (audience == null || audience.isBlank()) {
            throw new IllegalArgumentException("JWT audience must not be blank");
        }
        if (accessTokenTtl.isNegative() || accessTokenTtl.toSeconds() < 1) {
            throw new IllegalArgumentException("JWT access token lifetime must be at least one second");
        }
        this.jwtEncoder = jwtEncoder;
        this.clock = clock;
        this.issuer = issuer;
        this.audience = audience;
        this.accessTokenTtl = accessTokenTtl;
    }

    public String issue(InventoryUser user) {
        Instant issuedAt = clock.instant();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .subject(user.id().toString())
                .issuedAt(issuedAt)
                .expiresAt(issuedAt.plus(accessTokenTtl))
                .audience(java.util.List.of(audience))
                .claim("email", user.email())
                .claim("roles", user.roles())
                .build();
        JwsHeader header = JwsHeader.with(SignatureAlgorithm.RS256)
                .keyId(JwtSecurityConfiguration.JWT_KEY_ID)
                .build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    public Duration accessTokenTtl() {
        return accessTokenTtl;
    }
}
