package com.findit.service;

import com.findit.dto.AuthDtos.UpdateProfileRequest;
import com.findit.dto.AuthDtos.UserDto;
import com.findit.model.User;
import com.findit.repo.ItemRepository;
import com.findit.repo.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository users;
    private final ItemRepository items;
    private final AuthService authService;
    private final ActivityService activity;

    public UserService(
            UserRepository users,
            ItemRepository items,
            AuthService authService,
            ActivityService activity
    ) {
        this.users = users;
        this.items = items;
        this.authService = authService;
        this.activity = activity;
    }

    public UserDto getProfile(User user) {
        return authService.toUserDto(user);
    }

    @Transactional
    public UserDto updateProfile(User user, UpdateProfileRequest req) {
        String newName = req.fullName().trim();
        user.setFullName(newName);
        user.setPhone(req.phone() != null && !req.phone().trim().isEmpty() ? req.phone().trim() : null);
        user.setDepartment(req.department() != null && !req.department().trim().isEmpty() ? req.department().trim() : null);
        User saved = users.save(user);

        // Keep reporter display name in sync on user's items
        items.findByReporterEmailIgnoreCaseOrderByCreatedAtDesc(saved.getEmail())
                .forEach(item -> {
                    item.setReporterName(newName);
                    items.save(item);
                });

        activity.log(saved, "PROFILE_UPDATED", "USER", saved.getId(),
                saved.getFullName() + " updated their profile details.");

        return authService.toUserDto(saved);
    }
}
