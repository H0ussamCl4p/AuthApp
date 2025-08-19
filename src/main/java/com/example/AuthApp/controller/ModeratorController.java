package com.example.AuthApp.controller;

import com.example.AuthApp.dto.CreateUserRequest;
import com.example.AuthApp.dto.UpdateProfileRequest;
import com.example.AuthApp.service.ModeratorService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.nio.file.AccessDeniedException;
import java.util.Map;

@RestController
@RequestMapping("/api/mod")
@PreAuthorize("hasRole('MODERATOR')")
public class ModeratorController {

    private final ModeratorService moderatorService;

    public ModeratorController(ModeratorService moderatorService) {
        this.moderatorService = moderatorService;
    }

    // ✅ Get all users with role ROLE_USER, sorted
    @GetMapping("/users")
    public ResponseEntity<Map<String, Object>> getUsersOnly(
            @RequestParam(defaultValue = "username") String sortBy,
            @RequestParam(defaultValue = "asc") String direction) {

        Map<String, Object> response = moderatorService.getUsersOnlySorted(sortBy, direction);
        return ResponseEntity.ok(response);
    }

    // ✅ Update user with role ROLE_USER
    @PutMapping("/users/{email}")
    public ResponseEntity<String> updateUserByModerator(
            @PathVariable String email,
            @Valid @RequestBody UpdateProfileRequest request) throws AccessDeniedException {

        moderatorService.updateUserIfRoleUser(email, request);
        return ResponseEntity.ok("User updated successfully");
    }

    // ✅ Delete user with role ROLE_USER
    @DeleteMapping("/users/{email}")
    public ResponseEntity<String> deleteUserByModerator(@PathVariable String email) throws AccessDeniedException {
        moderatorService.deleteUserIfRoleUser(email);
        return ResponseEntity.ok("User deleted successfully");
    }

    // ✅ Create user with role ROLE_USER
    @PostMapping("/users")
    public ResponseEntity<String> createUser(@Valid @RequestBody CreateUserRequest request) {
        moderatorService.createUserByModerator(request);
        return ResponseEntity.ok("User created successfully");
    }
}
