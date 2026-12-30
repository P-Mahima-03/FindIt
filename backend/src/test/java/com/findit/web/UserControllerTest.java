package com.findit.web;

import com.findit.dto.AuthDtos.UpdateProfileRequest;
import com.findit.dto.AuthDtos.UserDto;
import com.findit.model.User;
import com.findit.security.CurrentUser;
import com.findit.service.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserControllerTest {

    @Mock
    private UserService userService;

    @Mock
    private CurrentUser currentUser;

    @Mock
    private User user;

    @InjectMocks
    private UserController userController;

    @Test
    void getProfileUsesCurrentUserAndReturnsProfile() {
        UserDto expected = mock(UserDto.class);
        when(currentUser.require()).thenReturn(user);
        when(userService.getProfile(user)).thenReturn(expected);

        assertSame(expected, userController.getProfile());

        verify(currentUser).require();
        verify(userService).getProfile(user);
    }

    @Test
    void updateProfilePassesRequestAndCurrentUser() {
        UpdateProfileRequest request =
                new UpdateProfileRequest("Mahima", "9876543210", "IT");
        UserDto expected = mock(UserDto.class);
        when(currentUser.require()).thenReturn(user);
        when(userService.updateProfile(user, request)).thenReturn(expected);

        assertSame(expected, userController.updateProfile(request));

        verify(currentUser).require();
        verify(userService).updateProfile(user, request);
    }
}
