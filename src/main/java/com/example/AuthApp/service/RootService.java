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
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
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
    @Transactional
    public void createUserByRoot(CreateUserRequest request, Role role) {
        final String username   = requireNotBlank(request.getUsername(), "Username is required").trim();
        final String email      = normalizeEmail(requireNotBlank(request.getEmail(), "Email is required"));
        final String rawPass    = requireNotBlank(request.getPassword(), "Password is required");
        final String phone      = requireNotBlank(request.getPhoneNumber(), "Phone number is required");
        final String firstName  = requireNotBlank(request.getFirstName(), "First name is required");
        final String lastName   = requireNotBlank(request.getLastName(), "Last name is required");
        final String region     = requireNotBlank(request.getRegion(), "Region is required");
        final String department = requireNotBlank(request.getDepartment(), "Department is required");
        final LocalDate dob     = Objects.requireNonNull(request.getDateOfBirth(), "Date of birth is required");

        // Uniqueness checks
        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new IllegalArgumentException("Username already exists");
        }
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new IllegalArgumentException("Email already exists");
        }
        if (userRepository.existsByPhoneNumber(phone)) {
            throw new IllegalArgumentException("Phone number already exists");
        }

        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(rawPass));
        user.setPhoneNumber(phone);

        // Required profile fields (entity has nullable=false)
        user.setFirstName(firstName);
        user.setLastName(lastName);
        user.setRegion(region);
        user.setDepartment(department);
        user.setDateOfBirth(dob);

        user.setRole(role);        // ROOT can assign any role
        user.setEnabled(true);     // Enabled by default; switch to email verification if you prefer
        user.setTwoFactorEnabled(false);

        // Do NOT touch OTP fields here

        userRepository.save(user);
    }

    /* =========================
       Update user profile (by email, case-insensitive)
       ========================= */
    @Transactional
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
    @Transactional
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
    @Transactional
    public void deleteUserByRoot(String email) {
        User user = userRepository.findByEmailIgnoreCase(normalizeEmail(email))
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        // Children (refresh tokens) will be removed via
        // @OneToMany(mappedBy="user", cascade=REMOVE, orphanRemoval=true) on User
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
