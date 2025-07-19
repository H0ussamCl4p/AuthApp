package com.example.AuthApp.controller;

import com.example.AuthApp.dto.CreateUserRequest;
import com.example.AuthApp.dto.UpdateProfileRequest;
import com.example.AuthApp.dto.UpdateRoleRequest;
import com.example.AuthApp.service.RootService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/root")
@PreAuthorize("hasRole('ROOT')")
public class RootController {

    private final RootService rootService;

    public RootController(RootService rootService) {
        this.rootService = rootService;
    }

    // ✅ Get all users (any role)
    @GetMapping("/users")
    public ResponseEntity<?> getAllUsers() {
        return ResponseEntity.ok(rootService.getAllUsers());
    }

    // ✅ Create a user with any role
    @PostMapping("/users")
    public ResponseEntity<String> createUser(@RequestBody CreateUserRequest request) {
        rootService.createUserByRoot(request, request.getRole());
        return ResponseEntity.ok("User created successfully");
    }

    // ✅ Update user profile (any role)
    @PutMapping("/users/{email}")
    public ResponseEntity<String> updateUser(@PathVariable String email, @RequestBody UpdateProfileRequest request) {
        rootService.updateUserByRoot(email, request);
        return ResponseEntity.ok("User profile updated successfully");
    }

    // ✅ Update user role
    @PutMapping("/users/{email}/role")
    public ResponseEntity<String> updateUserRole(@PathVariable String email, @RequestBody UpdateRoleRequest request) {
        rootService.updateUserRoleByRoot(email, request);
        return ResponseEntity.ok("User role updated successfully");
    }

    // ✅ Delete user
    @DeleteMapping("/users/{email}")
    public ResponseEntity<String> deleteUser(@PathVariable String email) {
        rootService.deleteUserByRoot(email);
        return ResponseEntity.ok("User deleted successfully");
    }
}
