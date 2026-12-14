package com.kronos.security;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtAuthFilterTest {

    private static final String SECRET = "dGVzdC1zZWNyZXQtdGVzdC1zZWNyZXQtdGVzdC1zZWNyZXQ=";

    @Mock
    private CustomUserDetailsService userDetailsService;
    @Mock
    private FilterChain chain;

    private final JwtService jwtService = new JwtService(SECRET, 60_000, 120_000);
    private final MockHttpServletRequest request = new MockHttpServletRequest();
    private final MockHttpServletResponse response = new MockHttpServletResponse();

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    private UserDetails user(boolean enabled) {
        return User.withUsername("a@b.com").password("x").disabled(!enabled)
                .authorities(List.of(new SimpleGrantedAuthority("ROLE_HOD"))).build();
    }

    private void run() throws Exception {
        new JwtAuthFilter(jwtService, userDetailsService).doFilter(request, response, chain);
        verify(chain).doFilter(request, response);
    }

    @Test
    void validAccessTokenAuthenticatesTheRequest() throws Exception {
        UserDetails user = user(true);
        when(userDetailsService.loadUserByUsername("a@b.com")).thenReturn(user);
        request.addHeader("Authorization", "Bearer " + jwtService.generateAccessToken(user));

        run();

        assertThat(SecurityContextHolder.getContext().getAuthentication().getName()).isEqualTo("a@b.com");
    }

    @Test
    void noHeaderLeavesTheRequestAnonymous() throws Exception {
        run();

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    void garbageTokenLeavesTheRequestAnonymous() throws Exception {
        request.addHeader("Authorization", "Bearer not-a-jwt");

        run();

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    void refreshTokenIsNotAcceptedAsAccess() throws Exception {
        UserDetails user = user(true);
        when(userDetailsService.loadUserByUsername("a@b.com")).thenReturn(user);
        request.addHeader("Authorization", "Bearer " + jwtService.generateRefreshToken(user));

        run();

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    void disabledUserIsNotAuthenticated() throws Exception {
        UserDetails user = user(false);
        when(userDetailsService.loadUserByUsername("a@b.com")).thenReturn(user);
        request.addHeader("Authorization", "Bearer " + jwtService.generateAccessToken(user));

        run();

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    void tokenOfADeletedUserIsNotAuthenticated() throws Exception {
        request.addHeader("Authorization", "Bearer " + jwtService.generateAccessToken(user(true)));
        when(userDetailsService.loadUserByUsername("a@b.com")).thenThrow(new UsernameNotFoundException("gone"));

        run();

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }
}
