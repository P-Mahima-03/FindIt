package com.findit.service;

import com.findit.dto.AuthDtos.AdminUpdateUserRequest;
import com.findit.dto.AuthDtos.CreateUserRequest;
import com.findit.dto.AuthDtos.UserDto;
import com.findit.dto.DashboardDtos.ActivityLogDto;
import com.findit.dto.DashboardDtos.AdminStatsDto;
import com.findit.exception.ApiException;
import com.findit.model.*;
import com.findit.repo.ActivityLogRepository;
import com.findit.repo.ClaimRepository;
import com.findit.repo.ItemRepository;
import com.findit.repo.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class AdminService {

    private final UserRepository users;
    private final ItemRepository items;
    private final ClaimRepository claims;
    private final ActivityLogRepository activityLogs;
    private final AuthService authService;
    private final DashboardService dashboardService;
    private final PasswordEncoder passwordEncoder;
    private final ActivityService activity;

    public AdminService(
            UserRepository users,
            ItemRepository items,
            ClaimRepository claims,
            ActivityLogRepository activityLogs,
            AuthService authService,
            DashboardService dashboardService,
            PasswordEncoder passwordEncoder,
            ActivityService activity
    ) {
        this.users = users;
        this.items = items;
        this.claims = claims;
        this.activityLogs = activityLogs;
        this.authService = authService;
        this.dashboardService = dashboardService;
        this.passwordEncoder = passwordEncoder;
        this.activity = activity;
    }

    public AdminStatsDto getStats() {
        long totalUsers = users.count();
        long activeUsers = users.countByEnabledTrue();
        long studentUsers = users.countByRole(Role.STUDENT);
        long staffUsers = users.countByRole(Role.STAFF);
        long moderatorUsers = users.countByRole(Role.MODERATOR);
        long adminUsers = users.countByRole(Role.ADMIN);

        long totalReports = items.count();
        long lostItems = items.countByType(ItemType.LOST);
        long foundItems = items.countByType(ItemType.FOUND);
        long handedOverItems = items.countByStatus(ItemStatus.HANDED_OVER);
        long recoveredItems = items.countByStatus(ItemStatus.CLAIMED) + handedOverItems;
        long restrictedItems = items.countByStatus(ItemStatus.RESTRICTED);
        long flaggedReports = items.countByFlaggedTrue();

        long totalClaims = claims.count();
        long pendingClaims = claims.countByStatus(ClaimStatus.PENDING);
        long approvedClaims = claims.countByStatus(ClaimStatus.APPROVED) + claims.countByStatus(ClaimStatus.HANDED_OVER);
        long rejectedClaims = claims.countByStatus(ClaimStatus.REJECTED);
        long disputedClaims = claims.countByDisputedTrue();

        double recoveryRate = totalReports == 0 ? 0.0 : Math.round((recoveredItems * 1000.0) / totalReports) / 10.0;

        return new AdminStatsDto(
                totalUsers, activeUsers, studentUsers, staffUsers, moderatorUsers, adminUsers,
                totalReports, lostItems, foundItems, recoveredItems, handedOverItems, restrictedItems, flaggedReports,
                totalClaims, pendingClaims, approvedClaims, rejectedClaims, disputedClaims,
                recoveryRate,
                dashboardService.buildCategoryBreakdown(),
                dashboardService.buildSevenDayTrend()
        );
    }

    public List<UserDto> listUsers() {
        return users.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(authService::toUserDto)
                .toList();
    }

    @Transactional
    public UserDto createUser(CreateUserRequest req, User admin) {
        String email = req.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflict("An account with this email already exists.");
        }
        User user = new User();
        user.setFullName(req.fullName().trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setPhone(req.phone() != null && !req.phone().isBlank() ? req.phone().trim() : null);
        user.setDepartment(req.department() != null && !req.department().isBlank() ? req.department().trim() : null);
        user.setRole(req.role());
        user.setEnabled(true);
        User saved = users.save(user);

        activity.log(admin, "USER_CREATED_BY_ADMIN", "USER", saved.getId(),
                admin.getFullName() + " created " + saved.getRole().name() + " account for " + saved.getEmail() + ".");

        return authService.toUserDto(saved);
    }

    @Transactional
    public UserDto updateUser(Long userId, AdminUpdateUserRequest req, User admin) {
        User target = users.findById(userId)
                .orElseThrow(() -> ApiException.notFound("User not found."));
        if (target.getId().equals(admin.getId()) && req.role() != Role.ADMIN) {
            throw ApiException.badRequest("You cannot remove your own admin privileges.");
        }
        if (target.getId().equals(admin.getId()) && Boolean.FALSE.equals(req.enabled())) {
            throw ApiException.badRequest("You cannot disable your own account.");
        }

        target.setFullName(req.fullName().trim());
        target.setPhone(req.phone() != null && !req.phone().isBlank() ? req.phone().trim() : null);
        target.setDepartment(req.department() != null && !req.department().isBlank() ? req.department().trim() : null);
        target.setRole(req.role());
        if (req.enabled() != null) {
            target.setEnabled(req.enabled());
        }
        User saved = users.save(target);

        activity.log(admin, "USER_UPDATED_BY_ADMIN", "USER", saved.getId(),
                admin.getFullName() + " updated account " + saved.getEmail() + " (role: " + saved.getRole() + ").");

        return authService.toUserDto(saved);
    }

    @Transactional
    public UserDto updateUserRole(Long userId, Role role, User admin) {
        if (role == null) {
            throw ApiException.badRequest("Role is required.");
        }
        User target = users.findById(userId)
                .orElseThrow(() -> ApiException.notFound("User not found."));
        if (target.getId().equals(admin.getId()) && role != Role.ADMIN) {
            throw ApiException.badRequest("You cannot remove your own admin privileges.");
        }
        target.setRole(role);
        User saved = users.save(target);

        activity.log(admin, "USER_ROLE_CHANGED", "USER", saved.getId(),
                admin.getFullName() + " changed " + saved.getEmail() + " role to " + role.name() + ".");

        return authService.toUserDto(saved);
    }

    @Transactional
    public UserDto updateUserStatus(Long userId, boolean enabled, User admin) {
        User target = users.findById(userId)
                .orElseThrow(() -> ApiException.notFound("User not found."));
        if (target.getId().equals(admin.getId()) && !enabled) {
            throw ApiException.badRequest("You cannot disable your own account.");
        }
        target.setEnabled(enabled);
        User saved = users.save(target);

        activity.log(admin, enabled ? "USER_ENABLED" : "USER_DISABLED", "USER", saved.getId(),
                admin.getFullName() + (enabled ? " enabled " : " disabled ") + saved.getEmail() + ".");

        return authService.toUserDto(saved);
    }

    public List<ActivityLogDto> getActivity() {
        return activityLogs.findTop50ByOrderByCreatedAtDesc()
                .stream()
                .map(ActivityLogDto::from)
                .toList();
    }
}
