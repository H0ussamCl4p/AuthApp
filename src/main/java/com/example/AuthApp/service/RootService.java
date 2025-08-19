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

    /* =========================
       Get all users (sorted by username ASC)
       ========================= */
    public Map<String, Object> getAllUsers() {
        List<User> allUsers = userRepository.findAll(Sort.by("username").ascending());

        List<UserProfileDto> userDtos = allUsers.stream()
                .map(this::toProfileDto)
                .collect(Collectors.toList());

        Map<String, Object> result = new HashMap<>();
        result.put("totalUsers", userDtos.size());
        result.put("users", userDtos);
        return result;
    }

    /* =========================
       Create user (ROOT can assign ANY role)
       ========================= */
    public void createUserByRoot(CreateUserRequest request, Role role) {
        final String username = request.getUsername().trim();
        final String email = normalizeEmail(request.getEmail());

        // Uniqueness checks
        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new IllegalArgumentException("Username already exists");
        }
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new IllegalArgumentException("Email already exists");
        }
        if (request.getPhoneNumber() != null && userRepository.existsByPhoneNumber(request.getPhoneNumber())) {
            throw new IllegalArgumentException("Phone number already exists");
        }

        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setPhoneNumber(request.getPhoneNumber());

        // Extended profile fields (optional in CreateUserRequest)
        user.setFirstName(request.getFirstName());
        user.setLastName(request.getLastName());
        user.setRegion(request.getRegion());
        user.setDepartment(request.getDepartment());
        user.setDateOfBirth(request.getDateOfBirth());

        user.setRole(role);      // ROOT can assign any role
        user.setEnabled(true);   // Enabled by default (switch to OTP flow if you prefer)
        user.setOtpCode(null);
        user.setOtpExpiry(null);

        userRepository.save(user);
    }

    /* =========================
       Update user profile (by email, case-insensitive)
       ========================= */
    public void updateUserByRoot(String email, UpdateProfileRequest request) {
        User user = userRepository.findByEmailIgnoreCase(normalizeEmail(email))
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        // Username change (uniqueness)
        if (notBlank(request.getUsername())) {
            String newUsername = request.getUsername().trim();
            if (!newUsername.equalsIgnoreCase(user.getUsername())
                    && userRepository.existsByUsernameIgnoreCase(newUsername)) {
                throw new IllegalArgumentException("Username already exists");
            }
            user.setUsername(newUsername);
        }

        // Phone change (uniqueness)
        if (notBlank(request.getPhoneNumber())) {
            String newPhone = request.getPhoneNumber();
            if (!newPhone.equals(user.getPhoneNumber())
                    && userRepository.existsByPhoneNumber(newPhone)) {
                throw new IllegalArgumentException("Phone number already exists");
            }
            user.setPhoneNumber(newPhone);
        }

        // Other optional fields
        if (notBlank(request.getFirstName()))  user.setFirstName(request.getFirstName());
        if (notBlank(request.getLastName()))   user.setLastName(request.getLastName());
        if (notBlank(request.getRegion()))     user.setRegion(request.getRegion());
        if (notBlank(request.getDepartment())) user.setDepartment(request.getDepartment());
        if (request.getDateOfBirth() != null)  user.setDateOfBirth(request.getDateOfBirth());

        userRepository.save(user);
    }

    /* =========================
       Update role (ROOT can assign ANY role)
       ========================= */
    public void updateUserRoleByRoot(String email, UpdateRoleRequest request) {
        User user = userRepository.findByEmailIgnoreCase(normalizeEmail(email))
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        if (request.getRole() == null) {
            throw new IllegalArgumentException("Role is required");
        }
        user.setRole(request.getRole());
        userRepository.save(user);
    }

    /* =========================
       Delete user (any role)
       ========================= */
    public void deleteUserByRoot(String email) {
        User user = userRepository.findByEmailIgnoreCase(normalizeEmail(email))
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        userRepository.delete(user);
    }

    /* =========================
       Helpers
       ========================= */
    private UserProfileDto toProfileDto(User u) {
        return new UserProfileDto(
                u.getUsername(),
                u.getEmail(),
                u.getPhoneNumber(),
                u.getFirstName(),
                u.getLastName(),
                u.getRegion(),
                u.getDepartment(),
                u.getDateOfBirth(),
                u.getRole(),
                u.isTwoFactorEnabled()
        );
    }

    private static boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }

    private String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase();
    }
}
