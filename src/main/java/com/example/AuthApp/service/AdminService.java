package com.example.AuthApp.service;

import com.example.AuthApp.dto.CreateUserRequest;
import com.example.AuthApp.dto.UpdateProfileRequest;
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
public class AdminService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // ✅ Get all users with role USER or MODERATOR, sorted
    public Map<String, Object> getAllUsersSorted(String sortBy, String direction) {
        Sort sort = direction.equalsIgnoreCase("desc") ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        List<User> allUsers = userRepository.findAll(sort);

        List<User> filteredUsers = allUsers.stream()
                .filter(user -> user.getRole() == Role.ROLE_USER || user.getRole() == Role.ROLE_MODERATOR)
                .toList();

        List<UserProfileDto> userDtos = filteredUsers.stream()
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

    // ✅ Create user with role USER or MODERATOR
    public void createUser(CreateUserRequest request) {
        if (userRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new IllegalArgumentException("User with this email already exists");
        }

        if (request.getRole() != Role.ROLE_USER && request.getRole() != Role.ROLE_MODERATOR) {
            throw new IllegalArgumentException("Admin can only create users with role USER or MODERATOR");
        }

        User newUser = new User();
        newUser.setUsername(request.getUsername());
        newUser.setEmail(request.getEmail());
        newUser.setPhoneNumber(request.getPhoneNumber());
        newUser.setPassword(passwordEncoder.encode(request.getPassword()));
        newUser.setRole(request.getRole());

        userRepository.save(newUser);
    }

    // ✅ Update user profile
    public void updateUserProfile(String email, UpdateProfileRequest request) {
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

    // ✅ Update user role
    public void updateUserRole(String email, Role newRole) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        if (newRole != Role.ROLE_USER && newRole != Role.ROLE_MODERATOR) {
            throw new IllegalArgumentException("Admin can only assign roles USER or MODERATOR");
        }

        user.setRole(newRole);
        userRepository.save(user);
    }

    // ✅ Delete user
    public void deleteUser(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        if (user.getRole() != Role.ROLE_USER && user.getRole() != Role.ROLE_MODERATOR) {
            throw new IllegalArgumentException("Cannot delete user with role: " + user.getRole());
        }

        userRepository.delete(user);
    }
}
