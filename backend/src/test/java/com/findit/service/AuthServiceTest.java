package com.findit.service;

import com.findit.dto.AuthDtos.*;
import com.findit.exception.ApiException;
import com.findit.model.Role;
import com.findit.model.User;
import com.findit.repo.ClaimRepository;
import com.findit.repo.ItemRepository;
import com.findit.repo.UserRepository;
import com.findit.security.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock UserRepository users;
    @Mock ItemRepository items;
    @Mock ClaimRepository claims;
    @Mock PasswordEncoder passwordEncoder;
    @Mock JwtService jwtService;
    @Mock AuthenticationManager authManager;
    @Mock ActivityService activity;

    @InjectMocks AuthService authService;

    private User mockUser() {
        User user = mock(User.class);
        when(user.getId()).thenReturn(1L);
        when(user.getFullName()).thenReturn("Mahima");
        when(user.getEmail()).thenReturn("mahima@example.com");
        when(user.getRole()).thenReturn(Role.STUDENT);
        when(user.isEnabled()).thenReturn(true);
        return user;
    }

    private void mockAuthResponse(User user) {
        when(jwtService.generateToken(
                user.getEmail(), user.getRole().name(), user.getId()
        )).thenReturn("test-token");
        when(jwtService.getExpirationMs()).thenReturn(3600000L);
        when(items.countByReporterEmailIgnoreCase(user.getEmail())).thenReturn(3L);
        when(claims.findByClaimantEmailIgnoreCaseOrderByCreatedAtDesc(user.getEmail()))
                .thenReturn(List.of());
    }

    @Test
    void registerCreatesStudentAccount() {
        RegisterRequest request = new RegisterRequest(
                " Mahima ", " MAHIMA@EXAMPLE.COM ",
                "password123", " 9876543210 ", " IT "
        );
        User savedUser = mockUser();

        when(users.existsByEmailIgnoreCase("mahima@example.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("encoded-password");
        when(users.save(any(User.class))).thenReturn(savedUser);
        mockAuthResponse(savedUser);

        AuthResponse response = authService.register(request);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(users).save(captor.capture());

        User created = captor.getValue();
        assertEquals("Mahima", created.getFullName());
        assertEquals("mahima@example.com", created.getEmail());
        assertEquals("encoded-password", created.getPasswordHash());
        assertEquals("9876543210", created.getPhone());
        assertEquals("IT", created.getDepartment());
        assertEquals(Role.STUDENT, created.getRole());
        assertTrue(created.isEnabled());
        assertEquals("test-token", response.token());
        verify(activity).log(any(), eq("USER_REGISTERED"), eq("USER"), any(), anyString());
    }

    @Test
    void registerRejectsDuplicateEmail() {
        RegisterRequest request = new RegisterRequest(
                "Mahima", "mahima@example.com", "password123", null, null
        );
        when(users.existsByEmailIgnoreCase("mahima@example.com")).thenReturn(true);

        assertThrows(ApiException.class, () -> authService.register(request));

        verify(users, never()).save(any(User.class));
    }

    @Test
    void registerConvertsBlankOptionalFieldsToNull() {
        RegisterRequest request = new RegisterRequest(
                "Mahima", "mahima@example.com", "password123", "   ", "  "
        );
        User savedUser = mockUser();

        when(users.existsByEmailIgnoreCase("mahima@example.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("encoded");
        when(users.save(any(User.class))).thenReturn(savedUser);
        mockAuthResponse(savedUser);

        authService.register(request);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(users).save(captor.capture());
        assertNull(captor.getValue().getPhone());
        assertNull(captor.getValue().getDepartment());
    }

    @Test
    void loginReturnsTokenForValidCredentials() {
        LoginRequest request = new LoginRequest("MAHIMA@EXAMPLE.COM", "password123");
        User user = mockUser();
        when(users.findByEmailIgnoreCase("mahima@example.com")).thenReturn(Optional.of(user));
        mockAuthResponse(user);

        AuthResponse response = authService.login(request);

        assertEquals("test-token", response.token());
        assertEquals("Bearer", response.tokenType());
        assertEquals(3600000L, response.expiresIn());
        verify(authManager).authenticate(any(UsernamePasswordAuthenticationToken.class));
        verify(activity).log(any(), eq("USER_LOGIN"), eq("USER"), any(), anyString());
    }

    @Test
    void loginRejectsDisabledAccount() {
        LoginRequest request = new LoginRequest("mahima@example.com", "password123");
        User user = mock(User.class);
        when(user.isEnabled()).thenReturn(false);
        when(users.findByEmailIgnoreCase("mahima@example.com")).thenReturn(Optional.of(user));

        assertThrows(ApiException.class, () -> authService.login(request));

        verify(activity, never()).log(any(), anyString(), anyString(), any(), anyString());
    }

    @Test
    void loginRejectsUnknownUser() {
        LoginRequest request = new LoginRequest("unknown@example.com", "password123");
        when(users.findByEmailIgnoreCase("unknown@example.com")).thenReturn(Optional.empty());

        assertThrows(ApiException.class, () -> authService.login(request));
    }

    @Test
    void loginPropagatesAuthenticationFailure() {
        LoginRequest request = new LoginRequest("mahima@example.com", "wrong");
        when(authManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException("Invalid credentials"));

        assertThrows(BadCredentialsException.class, () -> authService.login(request));

        verify(users, never()).findByEmailIgnoreCase(anyString());
    }

    @Test
    void toUserDtoIncludesReportAndClaimCounts() {
        User user = mockUser();
        when(items.countByReporterEmailIgnoreCase("mahima@example.com")).thenReturn(5L);
        when(claims.findByClaimantEmailIgnoreCaseOrderByCreatedAtDesc("mahima@example.com"))
                .thenReturn(List.of(mock(), mock()));

        UserDto result = authService.toUserDto(user);

        assertEquals("mahima@example.com", result.email());
        assertEquals(5L, result.reportCount());
        assertEquals(2L, result.claimCount());
        assertEquals(Role.STUDENT, result.role());
    }
}
