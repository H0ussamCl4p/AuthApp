package com.example.AuthApp.service;

import com.example.AuthApp.dto.CreateUserRequest;
import com.example.AuthApp.dto.UpdateProfileRequest;
import com.example.AuthApp.dto.UpdateRoleRequest;
import com.example.AuthApp.dto.UserProfileDto;
import com.example.AuthApp.model.Role;
import com.example.AuthApp.model.User;
import com.example.AuthApp.repository.UserRepository;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class RootService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public RootService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // ✅ Get all users
    public Map<String, Object> getAllUsers() {
        List<User> allUsers = userRepository.findAll(Sort.by("username").ascending());

        List<UserProfileDto> userDtos = allUsers.stream()
                .map(user -> new UserProfileDto(
                        user.getUsername(),
                        user.getEmail(),
                        user.getPhoneNumber(),
                        user.getRole()
                ))
                .collect(Collectors.toList());

        Map<String, Object> result = new HashMap<>();
        result.put("totalUsers", userDtos.size());
        result.put("users", userDtos);

        return result;
    }

    // ✅ Create user (can assign any role)
    public void createUserByRoot(CreateUserRequest request, Role role) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Email already exists");
        }

        User user = new User();
        user.setUsername(request.getUsername());
        user.setEmail(request.getEmail());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setPhoneNumber(request.getPhoneNumber());
        user.setRole(role);

        userRepository.save(user);
    }

    // ✅ Update user profile
    public void updateUserByRoot(String email, UpdateProfileRequest request) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        if (request.getUsername() != null && !request.getUsername().isBlank()) {
            user.setUsername(request.getUsername());
        }
        if (request.getPhoneNumber() != null && !request.getPhoneNumber().isBlank()) {
            user.setPhoneNumber(request.getPhoneNumber());
        }

        userRepository.save(user);
    }

    // ✅ Update role
    public void updateUserRoleByRoot(String email, UpdateRoleRequest request) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        user.setRole(request.getRole());
        userRepository.save(user);
    }

    // ✅ Delete user
    public void deleteUserByRoot(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        userRepository.delete(user);
    }
}
