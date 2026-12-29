package com.findit.web;

import com.findit.dto.AuthDtos.UpdateProfileRequest;
import com.findit.dto.AuthDtos.UserDto;
import com.findit.security.CurrentUser;
import com.findit.service.UserService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;
    private final CurrentUser currentUser;

    public UserController(UserService userService, CurrentUser currentUser) {
        this.userService = userService;
        this.currentUser = currentUser;
    }

    @GetMapping("/me")
    public UserDto getProfile() {
        return userService.getProfile(currentUser.require());
    }

    @PutMapping("/me")
    public UserDto updateProfile(@Valid @RequestBody UpdateProfileRequest request) {
        return userService.updateProfile(currentUser.require(), request);
    }
}
