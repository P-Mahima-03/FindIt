package com.findit.web;

import com.findit.dto.AuthDtos.*;
import com.findit.dto.ClaimDtos.ClaimDto;
import com.findit.dto.DashboardDtos.*;
import com.findit.dto.ItemDtos.*;
import com.findit.dto.RoleDtos.*;
import com.findit.model.*;
import com.findit.security.CurrentUser;
import com.findit.service.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminControllerTest {

    @Mock AdminService adminService;
    @Mock ItemService itemService;
    @Mock ClaimService claimService;
    @Mock CategoryService categoryService;
    @Mock CurrentUser currentUser;
    @Mock User admin;

    @InjectMocks AdminController controller;

    @Test
    void statsReturnsAdminStatistics() {
        AdminStatsDto stats = new AdminStatsDto(
                1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13,
                14, 15, 16, 17, 18, 75.0, List.of(), List.of());
        when(adminService.getStats()).thenReturn(stats);

        assertSame(stats, controller.stats());
    }

    @Test
    void usersReturnsAllUsers() {
        List<UserDto> users = List.of();
        when(adminService.listUsers()).thenReturn(users);

        assertSame(users, controller.users());
    }

    @Test
    void createUserUsesCurrentAdmin() {
        CreateUserRequest request = new CreateUserRequest(
                "Test User", "test@example.com", "password123",
                "1234567890", "IT", Role.STUDENT);
        when(currentUser.require()).thenReturn(admin);

        controller.createUser(request);

        verify(adminService).createUser(request, admin);
    }

    @Test
    void updateUserUsesCurrentAdmin() {
        AdminUpdateUserRequest request =
                new AdminUpdateUserRequest("Updated User", "1234567890", "IT", Role.STUDENT, true);
        when(currentUser.require()).thenReturn(admin);

        controller.updateUser(2L, request);

        verify(adminService).updateUser(2L, request, admin);
    }

    @Test
    void updateRolePassesRequestedRole() {
        UpdateUserRoleRequest request = new UpdateUserRoleRequest(Role.STAFF);
        when(currentUser.require()).thenReturn(admin);

        controller.updateRole(2L, request);

        verify(adminService).updateUserRole(2L, Role.STAFF, admin);
    }

    @Test
    void updateStatusPassesEnabledValue() {
        UpdateUserStatusRequest request = new UpdateUserStatusRequest(false);
        when(currentUser.require()).thenReturn(admin);

        controller.updateStatus(2L, request);

        verify(adminService).updateUserStatus(2L, false, admin);
    }

    @Test
    void itemsPassesAllFiltersAndPagination() {
        PageResponse<ItemDto> page =
                new PageResponse<>(List.of(), 1, 20, 0, 0, true, true);
        LocalDate from = LocalDate.of(2026, 1, 1);
        LocalDate to = LocalDate.of(2026, 12, 1);
        when(itemService.list(ItemType.LOST, "Electronics", ItemStatus.OPEN,
                true, "Library", from, to, "phone", 1, 20, "createdAt", "desc"))
                .thenReturn(page);

        assertSame(page, controller.items(ItemType.LOST, "Electronics", ItemStatus.OPEN,
                true, "Library", from, to, "phone", 1, 20));
    }

    @Test
    void unflagItemUsesCurrentAdmin() {
        when(currentUser.require()).thenReturn(admin);

        controller.unflagItem(10L);

        verify(itemService).unflag(10L, admin);
    }

    @Test
    void deleteItemUsesCurrentAdmin() {
        when(currentUser.require()).thenReturn(admin);

        controller.deleteItem(10L);

        verify(itemService).delete(10L, admin);
    }

    @Test
    void claimsReturnsAllClaims() {
        List<ClaimDto> claims = List.of();
        when(claimService.getAllClaims()).thenReturn(claims);

        assertSame(claims, controller.claims());
    }

    @Test
    void activityReturnsAdminActivity() {
        List<ActivityLogDto> activity = List.of();
        when(adminService.getActivity()).thenReturn(activity);

        assertSame(activity, controller.activity());
    }

    @Test
    void categoriesReturnsAllCategories() {
        List<CategoryDto> categories = List.of();
        when(categoryService.listAll()).thenReturn(categories);

        assertSame(categories, controller.categories());
    }

    @Test
    void createCategoryUsesCurrentAdmin() {
        CategoryRequest request = new CategoryRequest("Electronics", "Electronic items");
        when(currentUser.require()).thenReturn(admin);

        controller.createCategory(request);

        verify(categoryService).create(request, admin);
    }

    @Test
    void updateCategoryUsesCurrentAdmin() {
        CategoryRequest request = new CategoryRequest("Books", "Books and notes");
        when(currentUser.require()).thenReturn(admin);

        controller.updateCategory(3L, request);

        verify(categoryService).update(3L, request, admin);
    }

    @Test
    void toggleCategoryPassesActiveValue() {
        CategoryStatusRequest request = new CategoryStatusRequest(false);
        when(currentUser.require()).thenReturn(admin);

        controller.toggleCategory(3L, request);

        verify(categoryService).toggleStatus(3L, false, admin);
    }
}
