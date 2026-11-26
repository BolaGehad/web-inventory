package com.apex.inventory.auth;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.KeyPair;
import java.security.interfaces.RSAPublicKey;
import java.util.Map;

@RestController
public class JwtDiscoveryController {
    private final String issuer;
    private final Map<String, Object> publicJwkSet;

    public JwtDiscoveryController(
            KeyPair jwtKeyPair,
            @Value("${apex.jwt.issuer}") String issuer) {
        this.issuer = issuer;
        RSAKey publicKey = new RSAKey.Builder((RSAPublicKey) jwtKeyPair.getPublic())
                .algorithm(JWSAlgorithm.RS256)
                .keyID(JwtSecurityConfiguration.JWT_KEY_ID)
                .build();
        this.publicJwkSet = new JWKSet(publicKey).toJSONObject();
    }

    @GetMapping("/.well-known/openid-configuration")
    public Map<String, String> openIdConfiguration() {
        String normalizedIssuer = issuer.endsWith("/")
                ? issuer.substring(0, issuer.length() - 1)
                : issuer;
        return Map.of(
                "issuer", issuer,
                "jwks_uri", normalizedIssuer + "/.well-known/jwks.json");
    }

    @GetMapping("/.well-known/jwks.json")
    public Map<String, Object> jwks() {
        return publicJwkSet;
    }
}
