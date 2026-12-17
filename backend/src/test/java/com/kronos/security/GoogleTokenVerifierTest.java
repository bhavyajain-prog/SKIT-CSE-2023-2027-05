package com.kronos.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;

import java.time.Instant;
import java.util.List;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GoogleTokenVerifierTest {

    private static final String CLIENT_ID = "test-client-id.apps.googleusercontent.com";

    private Jwt jwt(Consumer<Jwt.Builder> change) {
        Jwt.Builder builder = Jwt.withTokenValue("token")
                .header("alg", "RS256")
                .claim("iss", "https://accounts.google.com")
                .claim("aud", List.of(CLIENT_ID))
                .subject("google-sub-1")
                .claim("email", "Asha@Kronos.Test")
                .claim("email_verified", true)
                .claim("name", "Asha Rao")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300));
        change.accept(builder);
        return builder.build();
    }

    private GoogleTokenVerifier verifierFor(Jwt jwt) {
        JwtDecoder decoder = token -> jwt;
        return new GoogleTokenVerifier(decoder, CLIENT_ID);
    }

    @Test
    void validTokenReturnsIdentityWithLowercaseEmail() {
        GoogleIdentity identity = verifierFor(jwt(b -> {
        })).verify("token");

        assertThat(identity.email()).isEqualTo("asha@kronos.test");
        assertThat(identity.name()).isEqualTo("Asha Rao");
        assertThat(identity.subject()).isEqualTo("google-sub-1");
    }

    @Test
    void acceptsTheIssuerWithoutScheme() {
        GoogleIdentity identity = verifierFor(jwt(b -> b.claim("iss", "accounts.google.com"))).verify("token");

        assertThat(identity.email()).isEqualTo("asha@kronos.test");
    }

    @Test
    void rejectsAnotherIssuer() {
        GoogleTokenVerifier verifier = verifierFor(jwt(b -> b.claim("iss", "https://evil.example.com")));

        assertThatThrownBy(() -> verifier.verify("token")).isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void rejectsATokenIssuedForAnotherApplication() {
        GoogleTokenVerifier verifier = verifierFor(jwt(b -> b.claim("aud", List.of("someone-else.apps.googleusercontent.com"))));

        assertThatThrownBy(() -> verifier.verify("token")).isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void rejectsAnUnverifiedEmail() {
        GoogleTokenVerifier verifier = verifierFor(jwt(b -> b.claim("email_verified", false)));

        assertThatThrownBy(() -> verifier.verify("token")).isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void rejectsATokenWithoutEmail() {
        GoogleTokenVerifier verifier = verifierFor(jwt(b -> b.claims(claims -> claims.remove("email"))));

        assertThatThrownBy(() -> verifier.verify("token")).isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void rejectsATokenTheDecoderRefuses() {
        JwtDecoder decoder = token -> {
            throw new BadJwtException("bad signature");
        };
        GoogleTokenVerifier verifier = new GoogleTokenVerifier(decoder, CLIENT_ID);

        assertThatThrownBy(() -> verifier.verify("token")).isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void rejectsEverythingWhenTheClientIdIsNotConfigured() {
        JwtDecoder decoder = token -> jwt(b -> {
        });
        GoogleTokenVerifier verifier = new GoogleTokenVerifier(decoder, "");

        assertThatThrownBy(() -> verifier.verify("token"))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Google login is not configured");
    }
}
