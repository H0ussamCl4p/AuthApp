package com.example.AuthApp.controller;

import com.example.AuthApp.dto.CreateUserRequest;
import com.example.AuthApp.dto.UpdateProfileRequest;
import com.example.AuthApp.dto.UpdateRoleRequest;
import com.example.AuthApp.service.AdminService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    // ✅ Get all users with roles USER and MODERATOR, sorted
    @GetMapping("/users")
    public ResponseEntity<Map<String, Object>> getUsers(
            @RequestParam(defaultValue = "username") String sortBy,
            @RequestParam(defaultValue = "asc") String direction) {
        return ResponseEntity.ok(adminService.getAllUsersSorted(sortBy, direction));
    }

    // ✅ Create user with role USER or MODERATOR
    @PostMapping("/users")
    public ResponseEntity<String> createUser(@RequestBody CreateUserRequest request) {
        adminService.createUser(request);
        return ResponseEntity.ok("User created successfully");
    }

    // ✅ Update user profile
    @PutMapping("/users/{email}/profile")
    public ResponseEntity<String> updateUserProfile(
            @PathVariable String email,
            @RequestBody UpdateProfileRequest request) {
        adminService.updateUserProfile(email, request);
        return ResponseEntity.ok("Profile updated successfully");
    }

    // ✅ Update user role
    @PutMapping("/users/{email}/role")
    public ResponseEntity<String> updateUserRole(
            @PathVariable String email,
            @RequestBody UpdateRoleRequest request) {
        adminService.updateUserRole(email, request.getRole());
        return ResponseEntity.ok("Role updated successfully");
    }

    // ✅ Delete user with role USER or MODERATOR
    @DeleteMapping("/users/{email}")
    public ResponseEntity<String> deleteUser(@PathVariable String email) {
        adminService.deleteUser(email);
        return ResponseEntity.ok("User deleted successfully");
    }
}
