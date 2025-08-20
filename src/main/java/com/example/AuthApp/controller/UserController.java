package com.example.AuthApp.controller;

import com.example.AuthApp.dto.UpdateProfileRequest;
import com.example.AuthApp.dto.UserProfileDto;
import com.example.AuthApp.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api/user")
public class UserController {

    private final UserService userService;
    public UserController(UserService userService) { this.userService = userService; }

    // Authenticated users only: USER, ADMIN, ROOT
    @PreAuthorize("hasAnyRole('USER','ADMIN','ROOT')")
    @GetMapping("/profile")
    public ResponseEntity<UserProfileDto> getProfile(Authentication authentication) {
        String email = authentication.getName(); // CustomUserDetails#getUsername() returns email
        return ResponseEntity.ok(userService.getUserProfile(email));
    }

    // Authenticated users only: USER, ADMIN, ROOT
    @PreAuthorize("hasAnyRole('USER','ADMIN','ROOT')")
    @PutMapping("/profile")
    public ResponseEntity<Map<String, Object>> updateProfile(
            @Valid @RequestBody UpdateProfileRequest request,
            Authentication authentication
    ) {
        String email = authentication.getName();
        userService.updateUserProfile(email, request);
        return ResponseEntity.ok(Map.of(
                "timestamp", Instant.now().toString(),
                "message", "Profile updated successfully"
        ));
    }
}
