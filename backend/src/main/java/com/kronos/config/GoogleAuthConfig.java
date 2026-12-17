package com.kronos.config;

import com.kronos.security.GoogleTokenVerifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

@Configuration
public class GoogleAuthConfig {

    private static final String GOOGLE_CERTS_URI = "https://www.googleapis.com/oauth2/v3/certs";

    @Bean
    public GoogleTokenVerifier googleTokenVerifier(@Value("${app.google.client-id:}") String clientId) {
        JwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(GOOGLE_CERTS_URI).build();
        return new GoogleTokenVerifier(decoder, clientId);
    }
}
