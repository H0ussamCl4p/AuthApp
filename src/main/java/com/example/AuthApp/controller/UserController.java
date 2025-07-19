package com.example.AuthApp.controller;

import com.example.AuthApp.dto.UpdateProfileRequest;
import com.example.AuthApp.dto.UserProfileDto;
import com.example.AuthApp.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/user") // Use a consistent path like /api/user
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    // Allow all authenticated users (USER, MODERATOR, ADMIN, ROOT)
    @PreAuthorize("hasAnyRole('USER', 'MODERATOR', 'ADMIN', 'ROOT')")
    @GetMapping("/profile")
    public ResponseEntity<UserProfileDto> getProfile(Authentication authentication) {
        String email = authentication.getName();  // now this will be the correct email
        UserProfileDto profile = userService.getUserProfile(email);
        return ResponseEntity.ok(profile);
    }


    @PreAuthorize("hasAnyRole('USER', 'MODERATOR', 'ADMIN', 'ROOT')")
    @PutMapping("/profile")
    public ResponseEntity<String> updateProfile(
            @RequestBody UpdateProfileRequest request,
            Authentication authentication) {
        String email = authentication.getName();
        userService.updateUserProfile(email, request);
        return ResponseEntity.ok("Profile updated successfully");
    }
}
