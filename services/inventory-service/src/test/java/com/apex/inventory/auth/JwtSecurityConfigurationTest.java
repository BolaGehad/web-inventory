package com.apex.inventory.auth;

import org.junit.jupiter.api.Test;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtSecurityConfigurationTest {
    private final JwtSecurityConfiguration configuration = new JwtSecurityConfiguration();

    @Test
    void loadsMatchingRsaKeysFromPkcs8AndX509DerBase64() throws Exception {
        KeyPair generated = keyPair(2048);

        KeyPair loaded = configuration.jwtKeyPair(
                encode(generated.getPrivate().getEncoded()), encode(generated.getPublic().getEncoded()));

        assertEquals(generated.getPublic(), loaded.getPublic());
        assertEquals(generated.getPrivate(), loaded.getPrivate());
    }

    @Test
    void rejectsMismatchedRsaKeyPair() throws Exception {
        KeyPair privateKey = keyPair(2048);
        KeyPair otherPublicKey = keyPair(2048);

        assertThrows(IllegalStateException.class, () -> configuration.jwtKeyPair(
                encode(privateKey.getPrivate().getEncoded()), encode(otherPublicKey.getPublic().getEncoded())));
    }

    @Test
    void rejectsRsaKeySmallerThan2048Bits() throws Exception {
        KeyPair smallKey = keyPair(1024);

        assertThrows(IllegalStateException.class, () -> configuration.jwtKeyPair(
                encode(smallKey.getPrivate().getEncoded()), encode(smallKey.getPublic().getEncoded())));
    }

    private static KeyPair keyPair(int bits) throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(bits);
        return generator.generateKeyPair();
    }

    private static String encode(byte[] der) {
        return Base64.getEncoder().encodeToString(der);
    }
}
