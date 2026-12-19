package com.kronos.service;

import com.kronos.security.CustomUserDetailsService;
import com.kronos.security.GoogleIdentity;
import com.kronos.security.GoogleTokenVerifier;
import com.kronos.security.JwtService;
import com.kronos.web.dto.AuthDtos.AuthResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GoogleAuthServiceTest {

    @Mock
    private GoogleTokenVerifier verifier;

    @Mock
    private CustomUserDetailsService userDetailsService;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private GoogleAuthService service;

    private UserDetails user(boolean enabled) {
        return User.withUsername("asha@kronos.test").password("x").disabled(!enabled)
                .authorities(List.of(new SimpleGrantedAuthority("ROLE_FACULTY"))).build();
    }

    @Test
    void returnsTokensForARegisteredUser() {
        UserDetails details = user(true);
        when(verifier.verify("id-token")).thenReturn(new GoogleIdentity("asha@kronos.test", "Asha", "sub-1"));
        when(userDetailsService.loadUserByUsername("asha@kronos.test")).thenReturn(details);
        when(jwtService.generateAccessToken(details)).thenReturn("access");
        when(jwtService.generateRefreshToken(details)).thenReturn("refresh");
        when(jwtService.getAccessExpirySeconds()).thenReturn(900L);

        AuthResponse response = service.login("id-token");

        assertThat(response.accessToken()).isEqualTo("access");
        assertThat(response.refreshToken()).isEqualTo("refresh");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresInSeconds()).isEqualTo(900L);
    }

    @Test
    void rejectsAGoogleEmailThatHasNoAccount() {
        when(verifier.verify("id-token")).thenReturn(new GoogleIdentity("nobody@kronos.test", "Nobody", "sub-2"));
        when(userDetailsService.loadUserByUsername("nobody@kronos.test"))
                .thenThrow(new UsernameNotFoundException("missing"));

        assertThatThrownBy(() -> service.login("id-token")).isInstanceOf(BadCredentialsException.class);

        verify(jwtService, never()).generateAccessToken(any());
    }

    @Test
    void rejectsADisabledAccount() {
        UserDetails details = user(false);
        when(verifier.verify("id-token")).thenReturn(new GoogleIdentity("asha@kronos.test", "Asha", "sub-1"));
        when(userDetailsService.loadUserByUsername("asha@kronos.test")).thenReturn(details);

        assertThatThrownBy(() -> service.login("id-token")).isInstanceOf(BadCredentialsException.class);

        verify(jwtService, never()).generateAccessToken(any());
    }

    @Test
    void stopsWhenTheTokenIsNotValid() {
        when(verifier.verify("bad-token")).thenThrow(new BadCredentialsException("bad"));

        assertThatThrownBy(() -> service.login("bad-token")).isInstanceOf(BadCredentialsException.class);

        verifyNoInteractions(userDetailsService, jwtService);
    }
}
