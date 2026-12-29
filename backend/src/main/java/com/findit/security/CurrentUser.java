package com.findit.security;

import com.findit.exception.ApiException;
import com.findit.model.User;
import com.findit.repo.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class CurrentUser {

    private final UserRepository users;

    public CurrentUser(UserRepository users) {
        this.users = users;
    }

    public User require() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            throw ApiException.unauthorized("Authentication required");
        }
        String email = auth.getName();
        User user = users.findByEmailIgnoreCase(email)
                .orElseThrow(() -> ApiException.unauthorized("User account not found"));
        if (!user.isEnabled()) {
            throw ApiException.forbidden("Your account has been disabled");
        }
        return user;
    }
}
