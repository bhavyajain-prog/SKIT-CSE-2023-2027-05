package com.kronos.service;

import com.kronos.security.CustomUserDetailsService;
import com.kronos.security.JwtService;
import com.kronos.web.dto.AuthDtos.AuthResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.doThrow;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final String SECRET = "dGVzdC1zZWNyZXQtdGVzdC1zZWNyZXQtdGVzdC1zZWNyZXQ=";

    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private CustomUserDetailsService userDetailsService;

    private final JwtService jwtService = new JwtService(SECRET, 60_000, 120_000);

    private AuthService service() {
        return new AuthService(authenticationManager, userDetailsService, jwtService);
    }

    private static UserDetails user(boolean enabled) {
        return User.withUsername("a@b.com").password("x").authorities(List.of()).disabled(!enabled).build();
    }

    @Test
    void loginReturnsAnAccessAndRefreshPair() {
        when(userDetailsService.loadUserByUsername("a@b.com")).thenReturn(user(true));

        AuthResponse response = service().login("a@b.com", "pw");

        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(jwtService.parse(response.accessToken()).get("type")).isEqualTo(JwtService.TYPE_ACCESS);
        assertThat(jwtService.parse(response.refreshToken()).get("type")).isEqualTo(JwtService.TYPE_REFRESH);
        assertThat(response.expiresInSeconds()).isEqualTo(60);
    }

    @Test
    void wrongPasswordFailsBeforeAnyTokenIsIssued() {
        doThrow(new BadCredentialsException("bad")).when(authenticationManager).authenticate(any());

        assertThatThrownBy(() -> service().login("a@b.com", "nope")).isInstanceOf(BadCredentialsException.class);
        verify(userDetailsService, never()).loadUserByUsername(any());
    }

    @Test
    void refreshExchangesARefreshTokenForANewPair() {
        UserDetails user = user(true);
        when(userDetailsService.loadUserByUsername("a@b.com")).thenReturn(user);

        AuthResponse response = service().refresh(jwtService.generateRefreshToken(user));

        assertThat(jwtService.parse(response.accessToken()).getSubject()).isEqualTo("a@b.com");
    }

    @Test
    void accessTokenCannotBeUsedToRefresh() {
        String access = jwtService.generateAccessToken(user(true));

        assertThatThrownBy(() -> service().refresh(access)).isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void disabledAccountCannotRefresh() {
        UserDetails disabled = user(false);
        when(userDetailsService.loadUserByUsername("a@b.com")).thenReturn(disabled);

        assertThatThrownBy(() -> service().refresh(jwtService.generateRefreshToken(disabled)))
                .isInstanceOf(BadCredentialsException.class);
    }
}
