package com.findit.web;

import com.findit.dto.AuthDtos.*;
import com.findit.model.User;
import com.findit.security.CurrentUser;
import com.findit.service.AuthService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private AuthService authService;

    @Mock
    private CurrentUser currentUser;

    @InjectMocks
    private AuthController authController;

    @Test
    void registerDelegatesToAuthServiceAndReturnsResponse() {
        RegisterRequest request = new RegisterRequest(
                "Mahima", "mahima@example.com", "password123", "9876543210", "IT");
        AuthResponse expected = mock(AuthResponse.class);
        when(authService.register(request)).thenReturn(expected);

        AuthResponse result = authController.register(request);

        assertSame(expected, result);
        verify(authService).register(request);
    }

    @Test
    void loginDelegatesToAuthServiceAndReturnsResponse() {
        LoginRequest request = new LoginRequest("mahima@example.com", "password123");
        AuthResponse expected = mock(AuthResponse.class);
        when(authService.login(request)).thenReturn(expected);

        AuthResponse result = authController.login(request);

        assertSame(expected, result);
        verify(authService).login(request);
    }

    @Test
    void meUsesCurrentUserAndReturnsUserDto() {
        User user = mock(User.class);
        UserDto expected = mock(UserDto.class);
        when(currentUser.require()).thenReturn(user);
        when(authService.toUserDto(user)).thenReturn(expected);

        UserDto result = authController.me();

        assertSame(expected, result);
        verify(currentUser).require();
        verify(authService).toUserDto(user);
    }
}
