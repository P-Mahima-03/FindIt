package com.findit.dto;

import com.findit.model.Role;
import com.findit.model.User;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public final class AuthDtos {
    private AuthDtos() {}

    public record RegisterRequest(
            @NotBlank(message = "Full name is required")
            @Size(min = 2, max = 120, message = "Full name must be between 2 and 120 characters")
            String fullName,

            @NotBlank(message = "Email is required")
            @Email(message = "Please enter a valid email address")
            @Size(max = 254, message = "Email is too long")
            String email,

            @NotBlank(message = "Password is required")
            @Size(min = 6, max = 100, message = "Password must be at least 6 characters")
            String password,

            @Size(max = 40, message = "Phone number is too long")
            String phone,

            @Size(max = 120, message = "Department is too long")
            String department
    ) {}

    public record LoginRequest(
            @NotBlank(message = "Email is required")
            @Email(message = "Please enter a valid email address")
            @Size(max = 254, message = "Email is too long")
            String email,

            @NotBlank(message = "Password is required")
            String password
    ) {}

    public record CreateUserRequest(
            @NotBlank(message = "Full name is required")
            @Size(min = 2, max = 120, message = "Full name must be between 2 and 120 characters")
            String fullName,

            @NotBlank(message = "Email is required")
            @Email(message = "Please enter a valid email address")
            @Size(max = 254, message = "Email is too long")
            String email,

            @NotBlank(message = "Password is required")
            @Size(min = 6, max = 100, message = "Password must be at least 6 characters")
            String password,

            @Size(max = 40, message = "Phone number is too long")
            String phone,

            @Size(max = 120, message = "Department is too long")
            String department,

            @NotNull(message = "Role is required")
            Role role
    ) {}

    public record AdminUpdateUserRequest(
            @NotBlank(message = "Full name is required")
            @Size(min = 2, max = 120, message = "Full name must be between 2 and 120 characters")
            String fullName,

            @Size(max = 40, message = "Phone number is too long")
            String phone,

            @Size(max = 120, message = "Department is too long")
            String department,

            @NotNull(message = "Role is required")
            Role role,

            Boolean enabled
    ) {}

    public record UserDto(
            Long id,
            String fullName,
            String email,
            String phone,
            String department,
            Role role,
            boolean enabled,
            LocalDateTime createdAt,
            long reportCount,
            long claimCount
    ) {
        public static UserDto from(User user) {
            return new UserDto(
                    user.getId(),
                    user.getFullName(),
                    user.getEmail(),
                    user.getPhone(),
                    user.getDepartment(),
                    user.getRole(),
                    user.isEnabled(),
                    user.getCreatedAt(),
                    0L,
                    0L
            );
        }

        public static UserDto from(User user, long reportCount, long claimCount) {
            return new UserDto(
                    user.getId(),
                    user.getFullName(),
                    user.getEmail(),
                    user.getPhone(),
                    user.getDepartment(),
                    user.getRole(),
                    user.isEnabled(),
                    user.getCreatedAt(),
                    reportCount,
                    claimCount
            );
        }
    }

    public record AuthResponse(
            String token,
            String tokenType,
            long expiresIn,
            UserDto user
    ) {}

    public record UpdateProfileRequest(
            @NotBlank(message = "Full name is required")
            @Size(min = 2, max = 120, message = "Full name must be between 2 and 120 characters")
            String fullName,

            @Size(max = 40, message = "Phone number is too long")
            String phone,

            @Size(max = 120, message = "Department is too long")
            String department
    ) {}

    public record UpdateUserRoleRequest(Role role) {}

    public record UpdateUserStatusRequest(boolean enabled) {}
}
