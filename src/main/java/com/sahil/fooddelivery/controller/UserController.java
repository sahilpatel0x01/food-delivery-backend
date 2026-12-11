package com.sahil.fooddelivery.controller;

import com.sahil.fooddelivery.dto.UserResponse;
import com.sahil.fooddelivery.security.CurrentUserService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final CurrentUserService currentUserService;

    public UserController(CurrentUserService currentUserService) {
        this.currentUserService = currentUserService;
    }

    /** Returns the profile of the currently authenticated user. */
    @GetMapping("/me")
    public UserResponse me() {
        return UserResponse.from(currentUserService.getCurrentUser());
    }
}
