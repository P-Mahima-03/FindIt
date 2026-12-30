package com.findit.security;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class JwtAuthenticationFilterTest {

    private final JwtService jwtService = mock(JwtService.class);
    private final UserDetailsService userDetailsService = mock(UserDetailsService.class);
    private final JwtAuthenticationFilter filter =
            new JwtAuthenticationFilter(jwtService, userDetailsService);

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void continuesWhenAuthorizationHeaderIsMissing() throws Exception {
        runFilter(null);
        verifyNoInteractions(jwtService, userDetailsService);
    }

    @Test
    void continuesWhenAuthorizationHeaderIsNotBearer() throws Exception {
        runFilter("Basic token");
        verifyNoInteractions(jwtService, userDetailsService);
    }

    @Test
    void continuesWhenTokenIsInvalid() throws Exception {
        when(jwtService.isValid("bad-token")).thenReturn(false);

        runFilter("Bearer bad-token");

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verifyNoInteractions(userDetailsService);
    }

    @Test
    void authenticatesEnabledUserWithValidToken() throws Exception {
        UserDetails user = User.withUsername("user@test.com")
                .password("password")
                .roles("USER")
                .build();

        when(jwtService.isValid("valid-token")).thenReturn(true);
        when(jwtService.extractEmail("valid-token")).thenReturn("user@test.com");
        when(userDetailsService.loadUserByUsername("user@test.com")).thenReturn(user);

        runFilter("Bearer valid-token");

        assertTrue(SecurityContextHolder.getContext().getAuthentication().isAuthenticated());
        assertEquals("user@test.com",
                SecurityContextHolder.getContext().getAuthentication().getName());
    }

    @Test
    void doesNotAuthenticateDisabledUser() throws Exception {
        UserDetails user = User.withUsername("disabled@test.com")
                .password("password")
                .disabled(true)
                .roles("USER")
                .build();

        when(jwtService.isValid("valid-token")).thenReturn(true);
        when(jwtService.extractEmail("valid-token")).thenReturn("disabled@test.com");
        when(userDetailsService.loadUserByUsername("disabled@test.com")).thenReturn(user);

        runFilter("Bearer valid-token");

        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void continuesWhenExtractEmailThrowsJwtException() throws Exception {
        when(jwtService.isValid("valid-token")).thenReturn(true);
        when(jwtService.extractEmail("valid-token")).thenThrow(new JwtException("invalid"));

        runFilter("Bearer valid-token");

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verifyNoInteractions(userDetailsService);
    }

    @Test
    void preservesExistingAuthentication() throws Exception {
        var existing = new UsernamePasswordAuthenticationToken(
                "existing@test.com", "password"
        );
        SecurityContextHolder.getContext().setAuthentication(existing);

        when(jwtService.isValid("valid-token")).thenReturn(true);
        when(jwtService.extractEmail("valid-token")).thenReturn("user@test.com");

        runFilter("Bearer valid-token");

        assertSame(existing, SecurityContextHolder.getContext().getAuthentication());
        verifyNoInteractions(userDetailsService);
    }

    private void runFilter(String authorization) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        if (authorization != null) {
            request.addHeader("Authorization", authorization);
        }

        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);
    }
}
