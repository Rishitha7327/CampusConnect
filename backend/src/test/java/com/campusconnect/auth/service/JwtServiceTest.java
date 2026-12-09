package com.campusconnect.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

class JwtServiceTest {

    private static final String ISSUER = "https://campusconnect.example.test";
    private static final SecretKey SIGNING_KEY = new SecretKeySpec(
            "unit-test-key-material-with-at-least-thirty-two-bytes".getBytes(StandardCharsets.UTF_8),
            "HmacSHA256");

    private final JwtEncoder encoder = new NimbusJwtEncoder(new ImmutableSecret<>(SIGNING_KEY));
    private final JwtDecoder decoder = createDecoder(SIGNING_KEY);
    private final JwtService jwtService = new JwtService(encoder, decoder, ISSUER);

    @Test
    void generatesAndValidatesFifteenMinuteAccessToken() {
        String token = jwtService.generateAccessToken(42L, "user@example.test", "STUDENT");

        Jwt decoded = jwtService.validateAccessToken(token);

        assertThat(decoded.getSubject()).isEqualTo("42");
        assertThat(decoded.getClaimAsString("email")).isEqualTo("user@example.test");
        assertThat(decoded.getClaimAsString("role")).isEqualTo("STUDENT");
        assertThat(decoded.getIssuer()).hasToString(ISSUER);
        assertThat(decoded.getIssuedAt()).isNotNull();
        assertThat(decoded.getExpiresAt()).isEqualTo(decoded.getIssuedAt().plus(Duration.ofMinutes(15)));
    }

    @Test
    void rejectsExpiredAndInvalidlySignedTokens() {
        String expiredToken = encodeToken(SIGNING_KEY, Instant.now().minusSeconds(120),
                Instant.now().minusSeconds(60), ISSUER);
        SecretKey otherKey = new SecretKeySpec(
                "different-test-key-material-with-at-least-thirty-two-bytes".getBytes(StandardCharsets.UTF_8),
                "HmacSHA256");
        String invalidlySignedToken = encodeToken(otherKey, Instant.now(), Instant.now().plusSeconds(60), ISSUER);

        assertThatThrownBy(() -> jwtService.validateAccessToken(expiredToken))
                .isInstanceOf(JwtException.class);
        assertThatThrownBy(() -> jwtService.validateAccessToken(invalidlySignedToken))
                .isInstanceOf(JwtException.class);
    }

    private static JwtDecoder createDecoder(SecretKey key) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(key)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(ISSUER));
        return decoder;
    }

    private static String encodeToken(SecretKey key, Instant issuedAt, Instant expiresAt, String issuer) {
        JwtEncoder tokenEncoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .subject("42")
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .build();
        return tokenEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    }
}
