package com.findit.security;

import com.findit.exception.ApiException;
import com.findit.model.User;
import com.findit.repo.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CurrentUserTest {

    private final UserRepository users = mock(UserRepository.class);
    private final CurrentUser currentUser = new CurrentUser(users);

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void requireReturnsEnabledAuthenticatedUser() {
        User user = mock(User.class);
        when(user.isEnabled()).thenReturn(true);
        when(users.findByEmailIgnoreCase("user@test.com")).thenReturn(Optional.of(user));

        authenticate("user@test.com");

        assertSame(user, currentUser.require());
    }

    @Test
    void requireRejectsMissingAuthentication() {
        assertThrows(ApiException.class, () -> currentUser.require());
    }

    @Test
    void requireRejectsUnknownUser() {
        when(users.findByEmailIgnoreCase("unknown@test.com")).thenReturn(Optional.empty());
        authenticate("unknown@test.com");

        assertThrows(ApiException.class, () -> currentUser.require());
    }

    @Test
    void requireRejectsDisabledUser() {
        User user = mock(User.class);
        when(user.isEnabled()).thenReturn(false);
        when(users.findByEmailIgnoreCase("disabled@test.com")).thenReturn(Optional.of(user));

        authenticate("disabled@test.com");

        assertThrows(ApiException.class, () -> currentUser.require());
    }

   private void authenticate(String email) {
    SecurityContextHolder.getContext().setAuthentication(
            UsernamePasswordAuthenticationToken.authenticated(
                    email, "password", java.util.Collections.emptyList()
            )
    );
}
}