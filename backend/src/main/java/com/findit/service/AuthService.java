package com.findit.service;

import com.findit.dto.AuthDtos.*;
import com.findit.exception.ApiException;
import com.findit.model.Role;
import com.findit.model.User;
import com.findit.repo.ClaimRepository;
import com.findit.repo.ItemRepository;
import com.findit.repo.UserRepository;
import com.findit.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Locale;

@Service
public class AuthService {

    private final UserRepository users;
    private final ItemRepository items;
    private final ClaimRepository claims;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authManager;
    private final ActivityService activity;

    public AuthService(
            UserRepository users,
            ItemRepository items,
            ClaimRepository claims,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            AuthenticationManager authManager,
            ActivityService activity
    ) {
        this.users = users;
        this.items = items;
        this.claims = claims;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authManager = authManager;
        this.activity = activity;
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        String email = req.email().trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflict("An account with this email already exists.");
        }

        User user = new User();
        user.setFullName(req.fullName().trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setPhone(trimToNull(req.phone()));
        user.setDepartment(trimToNull(req.department()));
        user.setRole(Role.STUDENT);
        user.setEnabled(true);
        user = users.save(user);

        activity.log(user, "USER_REGISTERED", "USER", user.getId(),
                user.getFullName() + " created a new account.");

        return buildAuthResponse(user);
    }

    public AuthResponse login(LoginRequest req) {
        String email = req.email().trim().toLowerCase(Locale.ROOT);
        authManager.authenticate(new UsernamePasswordAuthenticationToken(email, req.password()));

        User user = users.findByEmailIgnoreCase(email)
                .orElseThrow(() -> ApiException.unauthorized("Invalid email or password"));
        if (!user.isEnabled()) {
            throw ApiException.forbidden("Your account has been disabled. Contact an administrator.");
        }

        activity.log(user, "USER_LOGIN", "USER", user.getId(),
                user.getFullName() + " signed in.");

        return buildAuthResponse(user);
    }

    public UserDto toUserDto(User user) {
        long reportCount = items.countByReporterEmailIgnoreCase(user.getEmail());
        long claimCount = claims.findByClaimantEmailIgnoreCaseOrderByCreatedAtDesc(user.getEmail()).size();
        return UserDto.from(user, reportCount, claimCount);
    }

    private AuthResponse buildAuthResponse(User user) {
        String token = jwtService.generateToken(user.getEmail(), user.getRole().name(), user.getId());
        return new AuthResponse(token, "Bearer", jwtService.getExpirationMs(), toUserDto(user));
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
