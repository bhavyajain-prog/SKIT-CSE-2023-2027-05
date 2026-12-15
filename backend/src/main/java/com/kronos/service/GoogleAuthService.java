package com.kronos.service;

import com.kronos.security.CustomUserDetailsService;
import com.kronos.security.GoogleIdentity;
import com.kronos.security.GoogleTokenVerifier;
import com.kronos.security.JwtService;
import com.kronos.web.dto.AuthDtos.AuthResponse;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class GoogleAuthService {

    private final GoogleTokenVerifier verifier;
    private final CustomUserDetailsService userDetailsService;
    private final JwtService jwtService;

    public GoogleAuthService(GoogleTokenVerifier verifier, CustomUserDetailsService userDetailsService,
                             JwtService jwtService) {
        this.verifier = verifier;
        this.userDetailsService = userDetailsService;
        this.jwtService = jwtService;
    }

    public AuthResponse login(String idToken) {
        GoogleIdentity identity = verifier.verify(idToken);
        UserDetails user;
        try {
            user = userDetailsService.loadUserByUsername(identity.email());
        } catch (UsernameNotFoundException e) {
            throw new BadCredentialsException("No account for this Google email");
        }
        if (!user.isEnabled()) {
            throw new BadCredentialsException("Account disabled");
        }
        return new AuthResponse(
                jwtService.generateAccessToken(user),
                jwtService.generateRefreshToken(user),
                "Bearer",
                jwtService.getAccessExpirySeconds());
    }
}
