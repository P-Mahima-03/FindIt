package com.findit.service;

import com.findit.dto.AuthDtos.*;
import com.findit.exception.ApiException;
import com.findit.model.*;
import com.findit.repo.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminServiceTest {

    @Mock private UserRepository users;
    @Mock private ItemRepository items;
    @Mock private ClaimRepository claims;
    @Mock private ActivityLogRepository activityLogs;
    @Mock private AuthService authService;
    @Mock private DashboardService dashboardService;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private ActivityService activity;

    @InjectMocks private AdminService service;

    private User admin;
    private User target;

    @BeforeEach
    void setUp() {
        admin = new User();
        ReflectionTestUtils.setField(admin, "id", 1L);
        admin.setFullName("Admin");
        admin.setEmail("admin@findit.app");
        admin.setRole(Role.ADMIN);

        target = new User();
        ReflectionTestUtils.setField(target, "id", 2L);
        target.setFullName("Student");
        target.setEmail("student@example.com");
        target.setRole(Role.STUDENT);
    }

    @Test
    void getStatsCalculatesRecoveryRate() {
        when(users.count()).thenReturn(10L);
        when(users.countByEnabledTrue()).thenReturn(8L);
        when(users.countByRole(Role.STUDENT)).thenReturn(5L);
        when(users.countByRole(Role.STAFF)).thenReturn(2L);
        when(users.countByRole(Role.MODERATOR)).thenReturn(2L);
        when(users.countByRole(Role.ADMIN)).thenReturn(1L);
        when(items.count()).thenReturn(10L);
        when(items.countByType(ItemType.LOST)).thenReturn(6L);
        when(items.countByType(ItemType.FOUND)).thenReturn(4L);
        when(items.countByStatus(ItemStatus.HANDED_OVER)).thenReturn(2L);
        when(items.countByStatus(ItemStatus.CLAIMED)).thenReturn(1L);
        when(items.countByStatus(ItemStatus.RESTRICTED)).thenReturn(1L);
        when(items.countByFlaggedTrue()).thenReturn(2L);
        when(claims.count()).thenReturn(5L);
        when(claims.countByStatus(ClaimStatus.PENDING)).thenReturn(2L);
        when(claims.countByStatus(ClaimStatus.APPROVED)).thenReturn(1L);
        when(claims.countByStatus(ClaimStatus.HANDED_OVER)).thenReturn(1L);
        when(claims.countByStatus(ClaimStatus.REJECTED)).thenReturn(1L);
        when(claims.countByDisputedTrue()).thenReturn(1L);
        when(dashboardService.buildCategoryBreakdown()).thenReturn(List.of());
        when(dashboardService.buildSevenDayTrend()).thenReturn(List.of());

        var result = service.getStats();

        assertEquals(10, result.totalUsers());
        assertEquals(3, result.recoveredItems());
        assertEquals(2, result.handedOverItems());
        assertEquals(30.0, result.recoveryRate());
    }

    @Test
    void listUsersReturnsMappedUsers() {
        when(users.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(target));
        when(authService.toUserDto(target)).thenReturn(null);

        assertEquals(1, service.listUsers().size());
        verify(authService).toUserDto(target);
    }

    @Test
    void createUserNormalizesDetailsAndSaves() {
        CreateUserRequest request = new CreateUserRequest(
                "  Alex Kumar  ", "  ALEX@EXAMPLE.COM  ",
                "Password@123", " 9999999999 ", " IT ", Role.STAFF
        );

        when(users.existsByEmailIgnoreCase("alex@example.com")).thenReturn(false);
        when(passwordEncoder.encode("Password@123")).thenReturn("encoded");
        when(users.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(authService.toUserDto(any(User.class))).thenReturn(null);

        service.createUser(request, admin);

        verify(users).save(argThat(u ->
                u.getFullName().equals("Alex Kumar")
                && u.getEmail().equals("alex@example.com")
                && u.getPasswordHash().equals("encoded")
                && u.getPhone().equals("9999999999")
                && u.getDepartment().equals("IT")
                && u.getRole() == Role.STAFF
                && u.isEnabled()
        ));
        verify(activity).log(eq(admin), eq("USER_CREATED_BY_ADMIN"), eq("USER"), any(), anyString());
    }

    @Test
    void createUserRejectsDuplicateEmail() {
        CreateUserRequest request = new CreateUserRequest(
                "Alex", "alex@example.com", "Password@123",
                null, null, Role.STUDENT
        );
        when(users.existsByEmailIgnoreCase("alex@example.com")).thenReturn(true);

        assertThrows(ApiException.class, () -> service.createUser(request, admin));

        verify(users, never()).save(any());
    }

    @Test
    void updateUserChangesDetails() {
        when(users.findById(2L)).thenReturn(Optional.of(target));
        when(users.save(target)).thenReturn(target);
        when(authService.toUserDto(target)).thenReturn(null);

        AdminUpdateUserRequest request = new AdminUpdateUserRequest(
                "  Updated Name  ", " 1234567890 ", " IT ",
                Role.STAFF, false
        );

        service.updateUser(2L, request, admin);

        assertEquals("Updated Name", target.getFullName());
        assertEquals("1234567890", target.getPhone());
        assertEquals("IT", target.getDepartment());
        assertEquals(Role.STAFF, target.getRole());
        assertFalse(target.isEnabled());
        verify(activity).log(eq(admin), eq("USER_UPDATED_BY_ADMIN"), eq("USER"), any(), anyString());
    }

    @Test
    void updateUserRejectsRemovingOwnAdminRole() {
        when(users.findById(1L)).thenReturn(Optional.of(admin));

        AdminUpdateUserRequest request = new AdminUpdateUserRequest(
                "Admin", null, null, Role.STUDENT, true
        );

        assertThrows(ApiException.class, () -> service.updateUser(1L, request, admin));
        verify(users, never()).save(any());
    }

    @Test
    void updateUserRoleRejectsNullRole() {
        assertThrows(ApiException.class, () -> service.updateUserRole(2L, null, admin));
        verify(users, never()).save(any());
    }

    @Test
    void updateUserStatusRejectsDisablingOwnAccount() {
        when(users.findById(1L)).thenReturn(Optional.of(admin));

        assertThrows(ApiException.class, () -> service.updateUserStatus(1L, false, admin));
        verify(users, never()).save(any());
    }
}
