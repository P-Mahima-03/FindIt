package com.findit.service;

import com.findit.dto.AuthDtos.UpdateProfileRequest;
import com.findit.dto.AuthDtos.UserDto;
import com.findit.model.Item;
import com.findit.model.User;
import com.findit.repo.ItemRepository;
import com.findit.repo.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock UserRepository users;
    @Mock ItemRepository items;
    @Mock AuthService authService;
    @Mock ActivityService activity;

    @InjectMocks UserService userService;

    private User user;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setFullName("Mahima");
        user.setEmail("mahima@example.com");
    }

    @Test
    void getProfileReturnsUserDto() {
        UserDto dto = mock(UserDto.class);
        when(authService.toUserDto(user)).thenReturn(dto);

        assertSame(dto, userService.getProfile(user));
        verify(authService).toUserDto(user);
    }

    @Test
    void updateProfileChangesUserDetails() {
        UpdateProfileRequest request =
                new UpdateProfileRequest(" Updated Name ", " 9876543210 ", " IT ");

        when(users.save(user)).thenReturn(user);
        when(items.findByReporterEmailIgnoreCaseOrderByCreatedAtDesc(user.getEmail()))
                .thenReturn(List.of());
        UserDto dto = mock(UserDto.class);
        when(authService.toUserDto(user)).thenReturn(dto);

        UserDto result = userService.updateProfile(user, request);

        assertSame(dto, result);
        assertEquals("Updated Name", user.getFullName());
        assertEquals("9876543210", user.getPhone());
        assertEquals("IT", user.getDepartment());
        verify(activity).log(eq(user), eq("PROFILE_UPDATED"), eq("USER"),
                eq(user.getId()), contains("updated their profile details."));
    }

    @Test
    void updateProfileConvertsBlankPhoneAndDepartmentToNull() {
        UpdateProfileRequest request =
                new UpdateProfileRequest("Mahima Updated", "   ", "  ");

        when(users.save(user)).thenReturn(user);
        when(items.findByReporterEmailIgnoreCaseOrderByCreatedAtDesc(user.getEmail()))
                .thenReturn(List.of());
        when(authService.toUserDto(user)).thenReturn(mock(UserDto.class));

        userService.updateProfile(user, request);

        assertNull(user.getPhone());
        assertNull(user.getDepartment());
    }

    @Test
    void updateProfileTrimsNamePhoneAndDepartment() {
        UpdateProfileRequest request =
                new UpdateProfileRequest("  New Name  ", " 12345 ", " CSE ");

        when(users.save(user)).thenReturn(user);
        when(items.findByReporterEmailIgnoreCaseOrderByCreatedAtDesc(user.getEmail()))
                .thenReturn(List.of());
        when(authService.toUserDto(user)).thenReturn(mock(UserDto.class));

        userService.updateProfile(user, request);

        assertEquals("New Name", user.getFullName());
        assertEquals("12345", user.getPhone());
        assertEquals("CSE", user.getDepartment());
    }

    @Test
    void updateProfileSynchronizesReporterNamesOnItems() {
        Item first = new Item();
        Item second = new Item();

        when(users.save(user)).thenReturn(user);
        when(items.findByReporterEmailIgnoreCaseOrderByCreatedAtDesc(user.getEmail()))
                .thenReturn(List.of(first, second));
        when(authService.toUserDto(user)).thenReturn(mock(UserDto.class));

        userService.updateProfile(user,
                new UpdateProfileRequest("New Mahima", null, null));

        assertEquals("New Mahima", first.getReporterName());
        assertEquals("New Mahima", second.getReporterName());
        verify(items).save(first);
        verify(items).save(second);
    }

    @Test
    void updateProfileLogsActivityAndReturnsDto() {
        UpdateProfileRequest request =
                new UpdateProfileRequest("Mahima Updated", null, null);
        UserDto dto = mock(UserDto.class);

        when(users.save(user)).thenReturn(user);
        when(items.findByReporterEmailIgnoreCaseOrderByCreatedAtDesc(user.getEmail()))
                .thenReturn(List.of());
        when(authService.toUserDto(user)).thenReturn(dto);

        UserDto result = userService.updateProfile(user, request);

        assertSame(dto, result);
        verify(users).save(user);
        verify(activity).log(eq(user), eq("PROFILE_UPDATED"), eq("USER"),
                eq(user.getId()), anyString());
    }
}
