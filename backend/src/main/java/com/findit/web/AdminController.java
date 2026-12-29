package com.findit.web;

import com.findit.dto.AuthDtos.*;
import com.findit.dto.ClaimDtos.ClaimDto;
import com.findit.dto.DashboardDtos.ActivityLogDto;
import com.findit.dto.DashboardDtos.AdminStatsDto;
import com.findit.dto.ItemDtos.ItemDto;
import com.findit.dto.ItemDtos.PageResponse;
import com.findit.dto.RoleDtos.CategoryDto;
import com.findit.dto.RoleDtos.CategoryRequest;
import com.findit.dto.RoleDtos.CategoryStatusRequest;
import com.findit.model.ItemStatus;
import com.findit.model.ItemType;
import com.findit.security.CurrentUser;
import com.findit.service.AdminService;
import com.findit.service.CategoryService;
import com.findit.service.ClaimService;
import com.findit.service.ItemService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;
    private final ItemService itemService;
    private final ClaimService claimService;
    private final CategoryService categoryService;
    private final CurrentUser currentUser;

    public AdminController(
            AdminService adminService,
            ItemService itemService,
            ClaimService claimService,
            CategoryService categoryService,
            CurrentUser currentUser
    ) {
        this.adminService = adminService;
        this.itemService = itemService;
        this.claimService = claimService;
        this.categoryService = categoryService;
        this.currentUser = currentUser;
    }

    @GetMapping("/stats")
    public AdminStatsDto stats() {
        return adminService.getStats();
    }

    @GetMapping("/users")
    public List<UserDto> users() {
        return adminService.listUsers();
    }

    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    public UserDto createUser(@Valid @RequestBody CreateUserRequest req) {
        return adminService.createUser(req, currentUser.require());
    }

    @PutMapping("/users/{id}")
    public UserDto updateUser(@PathVariable Long id, @Valid @RequestBody AdminUpdateUserRequest req) {
        return adminService.updateUser(id, req, currentUser.require());
    }

    @PatchMapping("/users/{id}/role")
    public UserDto updateRole(@PathVariable Long id, @RequestBody UpdateUserRoleRequest req) {
        return adminService.updateUserRole(id, req.role(), currentUser.require());
    }

    @PatchMapping("/users/{id}/status")
    public UserDto updateStatus(@PathVariable Long id, @RequestBody UpdateUserStatusRequest req) {
        return adminService.updateUserStatus(id, req.enabled(), currentUser.require());
    }

    @GetMapping("/items")
    public PageResponse<ItemDto> items(
            @RequestParam(required = false) ItemType type,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) ItemStatus status,
            @RequestParam(required = false) Boolean flagged,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size
    ) {
        return itemService.list(type, category, status, flagged, location, dateFrom, dateTo, q, page, size, "createdAt", "desc");
    }

    @PostMapping("/items/{id}/unflag")
    public ItemDto unflagItem(@PathVariable Long id) {
        return itemService.unflag(id, currentUser.require());
    }

    @DeleteMapping("/items/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteItem(@PathVariable Long id) {
        itemService.delete(id, currentUser.require());
    }

    @GetMapping("/claims")
    public List<ClaimDto> claims() {
        return claimService.getAllClaims();
    }

    @GetMapping("/activity")
    public List<ActivityLogDto> activity() {
        return adminService.getActivity();
    }

    @GetMapping("/categories")
    public List<CategoryDto> categories() {
        return categoryService.listAll();
    }

    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryDto createCategory(@Valid @RequestBody CategoryRequest req) {
        return categoryService.create(req, currentUser.require());
    }

    @PutMapping("/categories/{id}")
    public CategoryDto updateCategory(@PathVariable Long id, @Valid @RequestBody CategoryRequest req) {
        return categoryService.update(id, req, currentUser.require());
    }

    @PatchMapping("/categories/{id}/status")
    public CategoryDto toggleCategory(@PathVariable Long id, @RequestBody CategoryStatusRequest req) {
        return categoryService.toggleStatus(id, req.active(), currentUser.require());
    }
}
