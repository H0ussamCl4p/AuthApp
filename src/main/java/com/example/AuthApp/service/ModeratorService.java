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
public class ModeratorService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public ModeratorService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // ✅ Get all ROLE_USER users with sorting
    public Map<String, Object> getUsersOnlySorted(String sortBy, String direction) {
        Sort sort = direction.equalsIgnoreCase("desc")
                ? Sort.by(sortBy).descending()
                : Sort.by(sortBy).ascending();

        List<User> allUsers = userRepository.findAll(sort);

        List<User> roleUserList = allUsers.stream()
                .filter(user -> user.getRole() == Role.ROLE_USER)
                .toList();

        List<UserProfileDto> userDtos = roleUserList.stream()
                .map(user -> new UserProfileDto(
                        user.getUsername(),
                        user.getEmail(),
                        user.getPhoneNumber(),
                        user.getRole()))
                .collect(Collectors.toList());

        Map<String, Object> result = new HashMap<>();
        result.put("totalUsers", roleUserList.size());
        result.put("users", userDtos);

        return result;
    }

    // ✅ Update user if role is ROLE_USER
    public void updateUserIfRoleUser(String email, UpdateProfileRequest request) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        if (user.getRole() != Role.ROLE_USER) {
            throw new RuntimeException("Access Denied: Cannot modify users with higher roles");
        }

        if (request.getUsername() != null && !request.getUsername().isBlank()) {
            user.setUsername(request.getUsername());
        }

        if (request.getPhoneNumber() != null && !request.getPhoneNumber().isBlank()) {
            user.setPhoneNumber(request.getPhoneNumber());
        }

        userRepository.save(user);
    }

    // ✅ Delete user if role is ROLE_USER
    public void deleteUserIfRoleUser(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        if (user.getRole() != Role.ROLE_USER) {
            throw new RuntimeException("Access Denied: Cannot delete users with higher roles");
        }

        userRepository.delete(user);
    }

    // ✅ Create user with ROLE_USER
    public void createUserByModerator(CreateUserRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Email is already taken");
        }

        User newUser = new User();
        newUser.setUsername(request.getUsername());
        newUser.setEmail(request.getEmail());
        newUser.setPhoneNumber(request.getPhoneNumber());
        newUser.setPassword(passwordEncoder.encode(request.getPassword()));
        newUser.setRole(Role.ROLE_USER); // Force role to ROLE_USER

        userRepository.save(newUser);
    }
}
