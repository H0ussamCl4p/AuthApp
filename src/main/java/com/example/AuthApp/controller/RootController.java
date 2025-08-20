package com.example.AuthApp.controller;

import com.example.AuthApp.dto.CreateUserRequest;
import com.example.AuthApp.dto.UpdateProfileRequest;
import com.example.AuthApp.dto.UpdateRoleRequest;
import com.example.AuthApp.service.RootService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api/root")
@PreAuthorize("hasRole('ROOT')")
public class RootController {

    private final RootService rootService;

    public RootController(RootService rootService) {
        this.rootService = rootService;
    }

    // Get all users (any role)
    @GetMapping("/users")
    public ResponseEntity<?> getAllUsers() {
        return ResponseEntity.ok(rootService.getAllUsers());
    }

    // Create a user with any role
    @PostMapping("/users")
    public ResponseEntity<Map<String, Object>> createUser(@Valid @RequestBody CreateUserRequest request) {
        rootService.createUserByRoot(request, request.getRole());

        // Location header -> /api/root/users/{email}
        URI location = URI.create("/api/root/users/" + request.getEmail());
        return ResponseEntity.created(location).body(Map.of(
                "timestamp", Instant.now().toString(),
                "message", "User created successfully"
        ));
    }

    // Update user profile (any role)
    @PutMapping("/users/{email}")
    public ResponseEntity<Map<String, Object>> updateUser(@PathVariable String email,
                                                          @Valid @RequestBody UpdateProfileRequest request) {
        rootService.updateUserByRoot(email, request);
        return ResponseEntity.ok(Map.of(
                "timestamp", Instant.now().toString(),
                "message", "User profile updated successfully"
        ));
    }

    // Update user role
    @PutMapping("/users/{email}/role")
    public ResponseEntity<Map<String, Object>> updateUserRole(@PathVariable String email,
                                                              @Valid @RequestBody UpdateRoleRequest request) {
        rootService.updateUserRoleByRoot(email, request);
        return ResponseEntity.ok(Map.of(
                "timestamp", Instant.now().toString(),
                "message", "User role updated successfully"
        ));
    }

    // Delete user
    @DeleteMapping("/users/{email}")
    public ResponseEntity<Void> deleteUser(@PathVariable String email) {
        rootService.deleteUserByRoot(email);
        return ResponseEntity.noContent().build(); // 204
    }
}
