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

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class AdminService {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "username","email","phoneNumber","firstName","lastName",
            "region","department","dateOfBirth","role","enabled","twoFactorEnabled"
    );

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /* =========================
       List users (USER/MODERATOR) with safe sorting
       ========================= */
    public Map<String, Object> getAllUsersSorted(String sortBy, String direction) {
        String safeSortBy = ALLOWED_SORT_FIELDS.contains(sortBy) ? sortBy : "username";
        Sort sort = "desc".equalsIgnoreCase(direction)
                ? Sort.by(safeSortBy).descending()
                : Sort.by(safeSortBy).ascending();

        List<User> filteredUsers = userRepository.findAll(sort).stream()
                .filter(u -> u.getRole() == Role.ROLE_USER || u.getRole() == Role.ROLE_MODERATOR)
                .toList();

        List<UserProfileDto> userDtos = filteredUsers.stream()
                .map(this::toProfileDto)
                .collect(Collectors.toList());

        Map<String, Object> result = new HashMap<>();
        result.put("totalUsers", userDtos.size());
        result.put("users", userDtos);
        return result;
    }

    /* =========================
       Create user (USER or MODERATOR)
       ========================= */
    public void createUser(CreateUserRequest request) {
        // Normalize / trim inputs
        final String username = requireNotBlank(request.getUsername(), "Username is required").trim();
        final String email = normalizeEmail(requireNotBlank(request.getEmail(), "Email is required"));
        final String rawPassword = requireNotBlank(request.getPassword(), "Password is required");

        // Allowed roles only
        if (request.getRole() != Role.ROLE_USER && request.getRole() != Role.ROLE_MODERATOR) {
            throw new IllegalArgumentException("Admin can only create users with role USER or MODERATOR");
        }

        // Uniqueness checks
        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new IllegalArgumentException("Username already exists");
        }
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new IllegalArgumentException("Email already exists");
        }
        if (notBlank(request.getPhoneNumber()) && userRepository.existsByPhoneNumber(request.getPhoneNumber())) {
            throw new IllegalArgumentException("Phone number already exists");
        }

        // Validate required profile fields to satisfy @Column(nullable=false)
        String firstName   = requireNotBlank(request.getFirstName(), "First name is required");
        String lastName    = requireNotBlank(request.getLastName(), "Last name is required");
        String region      = requireNotBlank(request.getRegion(), "Region is required");
        String department  = requireNotBlank(request.getDepartment(), "Department is required");
        LocalDate dob      = Objects.requireNonNull(request.getDateOfBirth(), "Date of birth is required");

        User u = new User();
        u.setUsername(username);
        u.setEmail(email);
        u.setPhoneNumber(request.getPhoneNumber());
        u.setPassword(passwordEncoder.encode(rawPassword));
        u.setRole(request.getRole());

        // Required profile fields
        u.setFirstName(firstName);
        u.setLastName(lastName);
        u.setRegion(region);
        u.setDepartment(department);
        u.setDateOfBirth(dob);

        // Admin-created accounts are enabled by default
        u.setEnabled(true);

        // Do NOT touch OTP fields here (emailOtpCode, twoFactorOtpCode, resetOtpCode) — they are purpose-specific.

        // 2FA default (off)
        u.setTwoFactorEnabled(false);

        userRepository.save(u);
    }

    /* =========================
       Update user profile (by email)
       ========================= */
    public void updateUserProfile(String email, UpdateProfileRequest request) {
        User user = userRepository.findByEmailIgnoreCase(normalizeEmail(email))
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        // username change (ensure uniqueness)
        if (notBlank(request.getUsername())) {
            String newUsername = request.getUsername().trim();
            if (!newUsername.equalsIgnoreCase(user.getUsername())
                    && userRepository.existsByUsernameIgnoreCase(newUsername)) {
                throw new IllegalArgumentException("Username already exists");
            }
            user.setUsername(newUsername);
        }

        // phone change (ensure uniqueness)
        if (notBlank(request.getPhoneNumber())) {
            String newPhone = request.getPhoneNumber();
            if (!newPhone.equals(user.getPhoneNumber())
                    && userRepository.existsByPhoneNumber(newPhone)) {
                throw new IllegalArgumentException("Phone number already exists");
            }
            user.setPhoneNumber(newPhone);
        }

        // other profile fields (optional partial updates)
        if (notBlank(request.getFirstName()))   user.setFirstName(request.getFirstName());
        if (notBlank(request.getLastName()))    user.setLastName(request.getLastName());
        if (notBlank(request.getRegion()))      user.setRegion(request.getRegion());
        if (notBlank(request.getDepartment()))  user.setDepartment(request.getDepartment());
        if (request.getDateOfBirth() != null)   user.setDateOfBirth(request.getDateOfBirth());

        userRepository.save(user);
    }

    /* =========================
       Update user role (by email)
       ========================= */
    public void updateUserRole(String email, Role newRole) {
        User user = userRepository.findByEmailIgnoreCase(normalizeEmail(email))
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        if (newRole != Role.ROLE_USER && newRole != Role.ROLE_MODERATOR) {
            throw new IllegalArgumentException("Admin can only assign roles USER or MODERATOR");
        }

        user.setRole(newRole);
        userRepository.save(user);
    }

    /* =========================
       Delete user (USER/MODERATOR only)
       ========================= */
    public void deleteUser(String email) {
        User user = userRepository.findByEmailIgnoreCase(normalizeEmail(email))
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        if (user.getRole() != Role.ROLE_USER && user.getRole() != Role.ROLE_MODERATOR) {
            throw new IllegalArgumentException("Cannot delete user with role: " + user.getRole());
        }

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

    private static String requireNotBlank(String s, String message) {
        if (s == null || s.isBlank()) throw new IllegalArgumentException(message);
        return s;
    }

    private String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase();
    }
}
